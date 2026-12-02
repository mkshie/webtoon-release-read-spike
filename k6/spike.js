// 작품 하나가 올라간 직후, 독자들이 요일 목록 → 작품 진입 → 회차 목록 → 회차 열람 → 읽음 기록 순서로 요청한다.
// 반복 한 번이 독자 한 명이다. RATE는 초당 들어오는 독자 수다.
import http from 'k6/http';
import { check } from 'k6';

const BASE_URL = __ENV.BASE_URL || 'http://host.docker.internal:8080';
const RATE = Number(__ENV.RATE || 20);
const DURATION = __ENV.DURATION || '60s';
const STAGE = __ENV.STAGE || 'stage0';
const MEMBERS = Number(__ENV.MEMBERS || 100000);
const WEBTOON_ID = Number(__ENV.WEBTOON_ID || 1);
const DAY = __ENV.DAY || 'MONDAY';
const ENDPOINTS = ['weekday', 'webtoon', 'episodes', 'viewer', 'read'];

const thresholds = {};
for (const name of ENDPOINTS) {
  // 요청 종류별 숫자를 요약에 남기려고 항상 통과하는 기준을 건다.
  thresholds[`http_req_duration{name:${name}}`] = ['max>=0'];
  thresholds[`http_reqs{name:${name}}`] = ['count>=0'];
  thresholds[`http_req_failed{name:${name}}`] = ['rate>=0'];
}

export const options = {
  scenarios: {
    readers: {
      executor: 'constant-arrival-rate',
      rate: RATE,
      timeUnit: '1s',
      duration: DURATION,
      // 가상 사용자 수는 k6가 맥 메모리를 다 쓰지 않도록 상한을 둔다. 모자라면 못 받은 독자로 센다.
      preAllocatedVUs: Number(__ENV.PRE_VUS || Math.min(500, Math.max(50, RATE * 2))),
      maxVUs: Number(__ENV.MAX_VUS || Math.min(1500, Math.max(200, RATE * 10))),
    },
  },
  thresholds,
  summaryTrendStats: ['avg', 'med', 'p(95)', 'p(99)', 'max'],
  discardResponseBodies: true,
};

export function setup() {
  // 방금 무료로 바뀐 회차(유료가 아닌 가장 최신 회차)를 찾는다.
  const res = http.get(`${BASE_URL}/api/webtoons/${WEBTOON_ID}/episodes?page=1&sort=DESC`, {
    responseType: 'text',
  });
  if (res.status !== 200) {
    throw new Error(`회차 목록 조회 실패: ${res.status}`);
  }
  const free = res.json('episodes').find((item) => !item.charge);
  if (!free) {
    throw new Error('무료 회차를 찾지 못했습니다');
  }
  return { episodeId: free.episodeId };
}

export default function (data) {
  const memberId = 1 + Math.floor(Math.random() * MEMBERS);
  const member = { headers: { 'X-Member-Id': String(memberId) } };

  const responses = [
    http.get(`${BASE_URL}/api/webtoons/weekday?day=${DAY}&order=update`, { tags: { name: 'weekday' } }),
    http.get(`${BASE_URL}/api/webtoons/${WEBTOON_ID}`, { tags: { name: 'webtoon' } }),
    http.get(`${BASE_URL}/api/webtoons/${WEBTOON_ID}/episodes?page=1&sort=DESC`,
      { ...member, tags: { name: 'episodes' } }),
    http.get(`${BASE_URL}/api/episodes/${data.episodeId}/viewer`, { ...member, tags: { name: 'viewer' } }),
    http.post(`${BASE_URL}/api/episodes/${data.episodeId}/read`, null, { ...member, tags: { name: 'read' } }),
  ];
  for (const res of responses) {
    check(res, { '2xx': (r) => r.status >= 200 && r.status < 300 });
  }
}

function metric(data, name) {
  return data.metrics[name] ? data.metrics[name].values : {};
}

export function handleSummary(data) {
  const durationSec = data.state.testRunDurationMs / 1000;
  const result = {
    stage: STAGE,
    rate: RATE,
    duration: DURATION,
    readers: metric(data, 'iterations').count || 0,
    droppedReaders: metric(data, 'dropped_iterations').count || 0,
    requests: metric(data, 'http_reqs').count || 0,
    rps: (metric(data, 'http_reqs').count || 0) / durationSec,
    failRate: metric(data, 'http_req_failed').rate || 0,
    p95: metric(data, 'http_req_duration')['p(95)'],
    endpoints: {},
  };
  for (const name of ENDPOINTS) {
    const d = metric(data, `http_req_duration{name:${name}}`);
    result.endpoints[name] = {
      count: metric(data, `http_reqs{name:${name}}`).count || 0,
      avg: d.avg,
      p95: d['p(95)'],
      p99: d['p(99)'],
      max: d.max,
      failRate: metric(data, `http_req_failed{name:${name}}`).rate || 0,
    };
  }
  const out = {};
  out[`/scripts/results/${STAGE}.json`] = JSON.stringify(result, null, 2);
  out.stdout = JSON.stringify(result) + '\n';
  return out;
}
