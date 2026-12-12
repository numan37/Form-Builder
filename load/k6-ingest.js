import http from 'k6/http';
import { check } from 'k6';
import { Counter } from 'k6/metrics';

const accepted = new Counter('ingest_accepted');
const baseUrl = __ENV.BASE_URL || 'http://localhost:8080';
const apiKey = __ENV.API_KEY;
const formId = __ENV.FORM_ID;

if (!apiKey || !formId) {
  throw new Error('Set API_KEY and FORM_ID before running the ingest load test');
}

export const options = {
  scenarios: {
    ingest: {
      executor: 'constant-arrival-rate',
      rate: 1000,
      timeUnit: '1s',
      duration: '10s',
      preAllocatedVUs: 200,
      maxVUs: 1000,
    },
  },
  thresholds: {
    checks: ['rate>0.99'],
    http_req_failed: ['rate<0.01'],
  },
};

export default function () {
  const response = http.post(
    `${baseUrl}/v1/forms/${formId}/records`,
    JSON.stringify({
      email: `load-${__VU}-${__ITER}@example.test`,
      source: 'k6',
    }),
    {
      headers: {
        'Content-Type': 'application/json',
        'Idempotency-Key': `k6-${__VU}-${__ITER}`,
        'X-API-Key': apiKey,
      },
    },
  );
  const ok = check(response, { 'record accepted': res => res.status === 202 });
  if (ok) accepted.add(1);
}
