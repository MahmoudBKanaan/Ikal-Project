import { afterEach, describe, expect, it, vi } from 'vitest';

import { apiRequest } from './http';

vi.mock('@react-native-community/netinfo', () => ({
  default: { fetch: vi.fn().mockResolvedValue({ isConnected: true }) },
}));
vi.mock('expo-crypto', () => ({
  randomUUID: vi.fn(() => '123e4567-e89b-42d3-a456-426614174000'),
}));
vi.mock('@/shared/auth/session-store', () => ({
  clearSession: vi.fn(),
  loadSession: vi.fn().mockResolvedValue(null),
  saveSession: vi.fn(),
}));
vi.mock('@/shared/auth/private-state-cleanup', () => ({
  clearPrivateClientState: vi.fn(),
}));
vi.mock('@/shared/i18n', () => ({ getLocale: () => 'en' }));
vi.mock('@/shared/config/runtime', () => ({
  runtime: { apiUrl: 'http://127.0.0.1:8080', requestTimeoutMs: 1_000 },
}));

afterEach(() => {
  vi.unstubAllGlobals();
});

describe('apiRequest error transport', () => {
  it('preserves a stable customer-login error code from the backend envelope', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        new Response(
          JSON.stringify({
            success: false,
            data: null,
            error: {
              code: 'security.customer_login.email_not_registered',
              message: 'No account is registered with this email address.',
            },
          }),
          { status: 401, headers: { 'content-type': 'application/json' } },
        ),
      ),
    );

    await expect(
      apiRequest('/api/v1/auth/customer/login', { method: 'POST' }),
    ).rejects.toMatchObject({
      code: 'security.customer_login.email_not_registered',
      message: 'No account is registered with this email address.',
      status: 401,
    });
  });

  it('classifies a failed fetch as an unavailable backend', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn().mockRejectedValue(new TypeError('Failed to fetch')),
    );

    await expect(
      apiRequest('/api/v1/auth/customer/login', { method: 'POST' }),
    ).rejects.toMatchObject({ code: 'BACKEND_UNAVAILABLE' });
  });
});
