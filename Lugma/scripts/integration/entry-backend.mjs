import assert from 'node:assert/strict';

const baseUrl = (process.env.EXPO_PUBLIC_API_URL ?? 'http://127.0.0.1:8080').replace(/\/$/, '');
async function get(path) {
  const response = await fetch(`${baseUrl}${path}`, { headers: { Accept: 'application/json', 'Accept-Language': 'ar' } });
  return { status: response.status, body: response.headers.get('content-type')?.includes('json') ? await response.json() : null };
}

const brand = await get('/api/v1/public/brands/LUQMA');
assert.equal(brand.status, 200, 'Luqma brand bootstrap must be available');
assert.equal(brand.body?.success, true, 'Luqma brand bootstrap must return a successful API envelope');
for (const path of ['/api/v1/public/mobile-config/LUQMA', '/api/v1/public/mobile-onboarding/LUQMA']) {
  const response = await get(path);
  assert.ok([200, 404].includes(response.status), `${path} must be implemented or return a controlled 404`);
}
console.log('Entry-screen backend integration passed.');
