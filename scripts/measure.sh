#!/usr/bin/env bash
# 같은 부하를 걸고 응답 시간, DB 쿼리 수, DB 연결 대기, CPU 사용량을 함께 잰다.
# 사용법: RATE=70 DURATION=60s scripts/measure.sh stage0
# WARMUP=0이면 준비 운동을 건너뛴다(계단식 측정에서 두 번째 계단부터).
set -euo pipefail

STAGE="${1:-stage0}"
RATE="${RATE:-70}"
DURATION="${DURATION:-60s}"
WARMUP="${WARMUP:-15s}"
APP_URL="${APP_URL:-http://localhost:8080}"
K6_IMAGE="grafana/k6:2.1.0"
K6_CONTAINER="readspike-k6"
OUT="k6/results"

cd "$(dirname "$0")/.."
mkdir -p "$OUT"

db_status() {
  docker compose exec -T mysql mysql -uroot -preadspike-root -N -B -e \
    "SHOW GLOBAL STATUS WHERE Variable_name IN ('Com_select','Com_insert','Com_update','Questions')" 2>/dev/null
}

app_metric() {
  curl -s "$APP_URL/actuator/metrics/$1" \
    | jq -r --arg s "$2" '.measurements[] | select(.statistic == $s) | .value'
}

run_k6() {
  local stage="$1" duration="$2"
  docker run --rm -i --name "$K6_CONTAINER" --add-host=host.docker.internal:host-gateway \
    -v "$PWD/k6:/scripts" \
    -e STAGE="$stage" -e RATE="$RATE" -e DURATION="$duration" \
    "$K6_IMAGE" run --quiet /scripts/spike.js > /dev/null
}

sample_pool() {
  local pid="$1"
  : > "$OUT/$STAGE-pool.txt"
  while kill -0 "$pid" 2>/dev/null; do
    echo "$(app_metric hikaricp.connections.active VALUE) $(app_metric hikaricp.connections.pending VALUE)" \
      >> "$OUT/$STAGE-pool.txt"
    sleep 2
  done
}

# CPU는 코어 수로 남긴다(100% = 코어 1개). k6와 MySQL은 컨테이너, 앱은 JVM 프로세스 기준.
sample_cpu() {
  local pid="$1" app_pid
  app_pid="$(pgrep -f 'ReadSpikeApplication' | head -1 || true)"
  : > "$OUT/$STAGE-cpu.txt"
  while kill -0 "$pid" 2>/dev/null; do
    local k6 mysql app
    k6="$(docker stats --no-stream --format '{{.CPUPerc}}' "$K6_CONTAINER" 2>/dev/null | tr -d '%' || true)"
    mysql="$(docker stats --no-stream --format '{{.CPUPerc}}' readspike-mysql 2>/dev/null | tr -d '%' || true)"
    app="$( [ -n "$app_pid" ] && ps -o %cpu= -p "$app_pid" | tr -d ' ' || echo 0)"
    [ -n "$k6" ] && echo "$k6 ${mysql:-0} ${app:-0}" >> "$OUT/$STAGE-cpu.txt"
  done
}

if [ "$WARMUP" != "0" ]; then
  echo "[$STAGE] 준비 운동 $WARMUP (초당 독자 $RATE명)"
  run_k6 "warmup" "$WARMUP"
fi

db_status > "$OUT/$STAGE-db-before.txt"
echo "$(app_metric hikaricp.connections.acquire COUNT) $(app_metric hikaricp.connections.acquire TOTAL_TIME)" \
  > "$OUT/$STAGE-acquire-before.txt"

echo "[$STAGE] 측정 $DURATION (초당 독자 $RATE명)"
run_k6 "$STAGE" "$DURATION" &
k6_pid=$!
sample_pool "$k6_pid" &
pool_pid=$!
sample_cpu "$k6_pid" &
cpu_pid=$!
wait "$k6_pid"
wait "$pool_pid" || true
wait "$cpu_pid" || true

db_status > "$OUT/$STAGE-db-after.txt"
echo "$(app_metric hikaricp.connections.acquire COUNT) $(app_metric hikaricp.connections.acquire TOTAL_TIME)" \
  > "$OUT/$STAGE-acquire-after.txt"
max_pool="$(app_metric hikaricp.connections.max VALUE)"

python3 - "$STAGE" "$OUT" "$max_pool" <<'PY'
import json, sys
stage, out, max_pool = sys.argv[1], sys.argv[2], float(sys.argv[3])

def status(path):
    values = {}
    for line in open(path):
        parts = line.split()
        if len(parts) == 2:
            values[parts[0]] = int(parts[1])
    return values

def pair(path):
    count, total = open(path).read().split()
    return float(count), float(total)

def rows(path, width):
    result = []
    for line in open(path):
        parts = line.split()
        if len(parts) == width:
            try:
                result.append(tuple(float(p) for p in parts))
            except ValueError:
                pass
    return result

def peak_avg(values):
    return (max(values), sum(values) / len(values)) if values else (0, 0)

before, after = status(f"{out}/{stage}-db-before.txt"), status(f"{out}/{stage}-db-after.txt")
diff = {k: after[k] - before[k] for k in after}
(c0, t0), (c1, t1) = pair(f"{out}/{stage}-acquire-before.txt"), pair(f"{out}/{stage}-acquire-after.txt")
pool = rows(f"{out}/{stage}-pool.txt", 2)
cpu = rows(f"{out}/{stage}-cpu.txt", 3)

result = json.load(open(f"{out}/{stage}.json"))
readers = max(result["readers"], 1)
result["db"] = {
    "select": diff.get("Com_select", 0),
    "insert": diff.get("Com_insert", 0),
    "update": diff.get("Com_update", 0),
    "queriesPerReader": (diff.get("Com_select", 0) + diff.get("Com_insert", 0) + diff.get("Com_update", 0)) / readers,
}
result["pool"] = {
    "max": max_pool,
    "acquireAvgMs": (t1 - t0) / (c1 - c0) * 1000 if c1 > c0 else 0,
    "activeMax": max((s[0] for s in pool), default=0),
    "pendingMax": max((s[1] for s in pool), default=0),
    "pendingAvg": sum(s[1] for s in pool) / len(pool) if pool else 0,
}
names = ["k6", "mysql", "app"]
result["cpuCores"] = {}
for i, name in enumerate(names):
    peak, avg = peak_avg([s[i] / 100 for s in cpu])
    result["cpuCores"][name] = {"max": peak, "avg": avg}
json.dump(result, open(f"{out}/{stage}.json", "w"), indent=2, ensure_ascii=False)

p, c = result["pool"], result["cpuCores"]
print(f"\n== {stage} ==")
print(f"초당 독자 목표 {result['rate']}명 / 처리한 독자 {result['readers']}명 / 못 받은 독자 {result['droppedReaders']}명")
print(f"전체 RPS {result['rps']:.1f}, p95 {result['p95']:.0f}ms, 실패율 {result['failRate']*100:.2f}%")
print(f"독자 한 명당 DB 쿼리 {result['db']['queriesPerReader']:.1f}개 "
      f"(SELECT {result['db']['select']}, INSERT {result['db']['insert']}, UPDATE {result['db']['update']})")
print(f"DB 연결 {p['max']:.0f}개 중 최대 {p['activeMax']:.0f}개 사용, "
      f"연결 대기 최대 {p['pendingMax']:.0f}건·평균 {p['pendingAvg']:.1f}건, 연결 받기까지 평균 {p['acquireAvgMs']:.1f}ms")
print(f"CPU(코어, 평균/최대) k6 {c['k6']['avg']:.1f}/{c['k6']['max']:.1f}, "
      f"MySQL {c['mysql']['avg']:.1f}/{c['mysql']['max']:.1f}, 앱 {c['app']['avg']:.1f}/{c['app']['max']:.1f}")
print(f"{'요청':<10}{'건수':>8}{'평균':>10}{'p95':>10}{'p99':>10}{'최대':>10}{'실패율':>9}")
for name, e in result["endpoints"].items():
    fmt = lambda v: f"{v:.0f}ms" if v is not None else "-"
    print(f"{name:<10}{e['count']:>8}{fmt(e['avg']):>10}{fmt(e['p95']):>10}{fmt(e['p99']):>10}{fmt(e['max']):>10}{e['failRate']*100:>8.2f}%")
PY
