const assert = require('node:assert/strict');
const test = require('node:test');

const plugin = require('./with-local-android-http');

test('allows the configured local HTTP host for API and signed storage URLs', () => {
  const previous = process.env.EXPO_PUBLIC_API_URL;
  process.env.EXPO_PUBLIC_API_URL = 'http://192.168.8.3:8080';
  try {
    const xml = plugin.networkSecurityConfig({ extra: {} });
    assert.match(xml, />192\.168\.8\.3</);
    assert.match(xml, />127\.0\.0\.1</);
    assert.match(xml, />10\.0\.2\.2</);
    assert.match(xml, /base-config cleartextTrafficPermitted="false"/);
  } finally {
    if (previous === undefined) delete process.env.EXPO_PUBLIC_API_URL;
    else process.env.EXPO_PUBLIC_API_URL = previous;
  }
});

test('does not add an HTTPS production host to the cleartext allowlist', () => {
  const previous = process.env.EXPO_PUBLIC_API_URL;
  process.env.EXPO_PUBLIC_API_URL = 'https://api.example.com';
  try {
    const xml = plugin.networkSecurityConfig({ extra: {} });
    assert.doesNotMatch(xml, /api\.example\.com/);
  } finally {
    if (previous === undefined) delete process.env.EXPO_PUBLIC_API_URL;
    else process.env.EXPO_PUBLIC_API_URL = previous;
  }
});
