const baseUrl = (process.env.EXPO_PUBLIC_API_URL || 'http://127.0.0.1:8080').replace(/\/$/, '');
const headers = { Accept: 'application/json', 'Accept-Language': 'en', 'Content-Type': 'application/json' };

async function post(path, body) {
  const response = await fetch(`${baseUrl}${path}`, { method: 'POST', headers, body: JSON.stringify(body) });
  const payload = await response.json().catch(() => null);
  return { response, payload };
}

const unknownEmail = `luqma-contract-${Date.now()}@example.invalid`;
const reset = await post('/api/v1/auth/password-reset/request', { email: unknownEmail });
if (reset.response.status !== 202 || reset.payload?.success !== true || reset.payload?.data?.accepted !== true) {
  throw new Error(`Password-reset contract failed: HTTP ${reset.response.status}`);
}

const login = await post('/api/v1/auth/customer/login', { email: unknownEmail, password: 'invalid-password-for-contract-test' });
if (login.response.ok || login.payload?.success !== false || !login.payload?.error) {
  throw new Error(`Customer-login safe failure contract failed: HTTP ${login.response.status}`);
}

console.log(`Luqma auth backend contract passed at ${baseUrl}`);
