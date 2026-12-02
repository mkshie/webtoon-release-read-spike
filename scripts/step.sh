#!/usr/bin/env bash
# 계단식으로 부하를 올려 그 단계가 버티는 한계를 찾는다.
# 통과 기준: 전체 요청 p95가 200ms 이하이고, 못 받은 독자 0명, 실패 0건.
# 처음 실패한 계단에서 멈추고, 마지막 통과 계단과 실패 계단 사이를 REFINE번 반으로 나눠 다시 잰다.
# 사용법: scripts/step.sh stage0 [초당 독자 수 ...]
set -euo pipefail

STAGE="${1:-stage0}"
shift || true
STEPS=("$@")
[ ${#STEPS[@]} -eq 0 ] && STEPS=(25 50 100 200 400 800 1600 3200)
STEP_DURATION="${STEP_DURATION:-30s}"
P95_LIMIT="${P95_LIMIT:-200}"
REFINE="${REFINE:-2}"
PAUSE="${PAUSE:-5}"
OUT="k6/results"

cd "$(dirname "$0")/.."
mkdir -p "$OUT"
: > "$OUT/$STAGE-steps.txt"

passed() {
  python3 - "$OUT/$1.json" "$P95_LIMIT" <<'PY'
import json, sys
r = json.load(open(sys.argv[1]))
ok = r["p95"] <= float(sys.argv[2]) and r["droppedReaders"] == 0 and r["failRate"] == 0
sys.exit(0 if ok else 1)
PY
}

run_step() {
  local rate="$1" warmup="$2" name="$STAGE-r$1"
  RATE="$rate" DURATION="$STEP_DURATION" WARMUP="$warmup" scripts/measure.sh "$name" | sed -n '/^== /,$p'
  echo "$rate" >> "$OUT/$STAGE-steps.txt"
  sleep "$PAUSE"
  passed "$name"
}

last_pass=0
first_fail=0
warmup="15s"
for rate in "${STEPS[@]}"; do
  if run_step "$rate" "$warmup"; then
    last_pass="$rate"
  else
    first_fail="$rate"
    break
  fi
  warmup=0
done

for _ in $(seq 1 "$REFINE"); do
  [ "$first_fail" -eq 0 ] || [ "$last_pass" -eq 0 ] && break
  mid=$(( (last_pass + first_fail) / 2 ))
  { [ "$mid" -le "$last_pass" ] || [ "$mid" -ge "$first_fail" ]; } && break
  if run_step "$mid" 0; then last_pass="$mid"; else first_fail="$mid"; fi
done

python3 - "$STAGE" "$OUT" "$P95_LIMIT" "$last_pass" "$first_fail" <<'PY'
import json, sys
stage, out, limit, last_pass, first_fail = sys.argv[1], sys.argv[2], float(sys.argv[3]), int(sys.argv[4]), int(sys.argv[5])
rates = [int(line) for line in open(f"{out}/{stage}-steps.txt") if line.strip()]
table = []
print(f"\n=== {stage} 계단식 결과 (통과: p95 {limit:.0f}ms 이하, 못 받은 독자 0, 실패 0) ===")
print(f"{'초당 독자':>8}{'RPS':>9}{'p95':>9}{'못 받음':>8}{'실패율':>8}{'쿼리/독자':>10}{'연결대기':>9}{'k6 CPU':>8}{'MySQL':>7}{'앱':>6}  판정")
for rate in sorted(set(rates)):
    r = json.load(open(f"{out}/{stage}-r{rate}.json"))
    ok = r["p95"] <= limit and r["droppedReaders"] == 0 and r["failRate"] == 0
    c = r["cpuCores"]
    table.append({"rate": rate, "rps": r["rps"], "p95": r["p95"], "dropped": r["droppedReaders"],
                  "failRate": r["failRate"], "queriesPerReader": r["db"]["queriesPerReader"],
                  "pendingAvg": r["pool"]["pendingAvg"], "cpuCores": c, "passed": ok,
                  "endpointP95": {k: v["p95"] for k, v in r["endpoints"].items()}})
    print(f"{rate:>8}{r['rps']:>9.1f}{r['p95']:>8.0f}ms{r['droppedReaders']:>8}{r['failRate']*100:>7.2f}%"
          f"{r['db']['queriesPerReader']:>10.1f}{r['pool']['pendingAvg']:>9.1f}"
          f"{c['k6']['max']:>8.1f}{c['mysql']['max']:>7.1f}{c['app']['max']:>6.1f}  {'통과' if ok else '실패'}")
summary = {"stage": stage, "p95LimitMs": limit, "limitReaders": last_pass,
           "firstFailReaders": first_fail or None, "steps": table}
json.dump(summary, open(f"{out}/{stage}-steps.json", "w"), indent=2, ensure_ascii=False)
print(f"\n한계: 초당 독자 {last_pass}명" + (f" (실패한 가장 낮은 계단 {first_fail}명)" if first_fail else " (준비한 계단 모두 통과)"))
print("CPU는 계단 중 최대값, 코어 수(1.0 = 코어 하나)")
PY
