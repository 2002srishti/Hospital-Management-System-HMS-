import http from 'k6/http';
import { check, sleep } from 'k6';

const baseUrl = __ENV.AI_BASE_URL || 'http://localhost:8086';

export const options = {
  vus: Number(__ENV.AI_LOAD_VUS || 1),
  duration: __ENV.AI_LOAD_DURATION || '20s',
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<1000'],
  },
};

export default function () {
  const token = __ENV[`AI_TEST_TOKEN_${__VU}`] || __ENV.AI_TEST_TOKEN;
  if (!token) {
    throw new Error(`Set AI_TEST_TOKEN_${__VU} or AI_TEST_TOKEN to a valid Keycloak access token`);
  }

  const response = http.get(`${baseUrl}/api/v1/assistant/conversations`, {
    headers: { Authorization: `Bearer ${token}` },
  });
  check(response, {
    'conversation endpoint responds successfully': (result) => result.status === 200,
  });
  sleep(1);
}
