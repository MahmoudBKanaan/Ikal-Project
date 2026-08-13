import { beforeEach, describe, expect, it, vi } from 'vitest';
import { apiRequest } from '@/shared/api/http';
import { ApiError } from '@/shared/api/errors';
import { clearSession, loadSession, saveSession } from '@/shared/auth/session-store';
import { authApi } from './auth-api';

vi.mock('@/shared/api/http', () => ({
  apiRequest: vi.fn(),
  jsonBody: (body: unknown) => ({ body: JSON.stringify(body), headers: { 'Content-Type': 'application/json' } }),
}));
vi.mock('@/shared/auth/session-store', () => ({
  createCookieSession: (userId: string) => ({ userId, expiresAt: 123 }),
  clearSession: vi.fn(),
  loadSession: vi.fn(),
  saveSession: vi.fn(),
}));

describe('authApi backend contract', () => {
  beforeEach(() => {
    vi.mocked(apiRequest).mockReset();
    vi.mocked(clearSession).mockReset();
    vi.mocked(loadSession).mockReset();
    vi.mocked(saveSession).mockReset();
  });

  it('posts registration to the implemented backend route and unwraps the envelope', async () => {
    const data = { userId: 'user', customerId: 'customer', userType: 'CUSTOMER' as const, customerStatus: 'ACTIVE', emailVerificationRequired: true };
    vi.mocked(apiRequest).mockResolvedValue({ success: true, data });
    await expect(authApi.register({ displayName: 'Customer', phone: '+966551234567', email: 'c@example.test', password: 'safe-password-123', consentAccepted: true })).resolves.toEqual(data);
    expect(apiRequest).toHaveBeenCalledWith('/api/v1/auth/register', expect.objectContaining({ method: 'POST', body: expect.any(String) }));
  });

  it('uses the customer login and password-reset routes', async () => {
    vi.mocked(apiRequest).mockResolvedValueOnce({ success: true, data: { userId: 'user', customerId: 'customer', ikalCompanyId: 'ikal', passwordResetRequired: false } });
    await authApi.login('c@example.test', 'safe-password-123');
    expect(apiRequest).toHaveBeenLastCalledWith('/api/v1/auth/customer/login', expect.objectContaining({
      method: 'POST',
      body: JSON.stringify({ identifier: 'c@example.test', password: 'safe-password-123' }),
    }));
    expect(saveSession).toHaveBeenCalledWith({ userId: 'user', expiresAt: 123 });
    vi.mocked(apiRequest).mockResolvedValueOnce({ success: true, data: { accepted: true } });
    await authApi.requestPasswordReset('c@example.test');
    expect(apiRequest).toHaveBeenLastCalledWith('/api/v1/auth/password-reset/request', expect.objectContaining({ method: 'POST' }));
    vi.mocked(apiRequest).mockResolvedValueOnce({ success: true, data: { confirmed: true } });
    await authApi.confirmPasswordReset('c@example.test', 'reset-token', 'new-password-123');
    expect(apiRequest).toHaveBeenLastCalledWith('/api/v1/auth/password-reset/confirm', expect.objectContaining({
      method: 'POST',
      body: JSON.stringify({ email: 'c@example.test', token: 'reset-token', newPassword: 'new-password-123' }),
    }));
  });

  it('restores only a matching active customer session from the authoritative backend', async () => {
    vi.mocked(loadSession).mockResolvedValue({ userId: 'user', accessToken: 'access', refreshToken: 'refresh', tokenType: 'Local', expiresAt: Date.now() + 60_000 });
    vi.mocked(apiRequest).mockResolvedValue({ success: true, data: { userId: 'user', userType: 'CUSTOMER', status: 'ACTIVE' } });
    await expect(authApi.restoreSession()).resolves.toBe(true);
    expect(apiRequest).toHaveBeenCalledWith('/api/v1/auth/session');
    expect(clearSession).not.toHaveBeenCalled();
  });

  it('clears an expired or backend-rejected session without replaying entry screens', async () => {
    vi.mocked(loadSession).mockResolvedValueOnce(null);
    await expect(authApi.restoreSession()).resolves.toBe(false);
    expect(apiRequest).not.toHaveBeenCalled();

    vi.mocked(loadSession).mockResolvedValueOnce({ userId: 'user', accessToken: 'access', expiresAt: Date.now() + 60_000 });
    vi.mocked(apiRequest).mockRejectedValueOnce(new ApiError('UNAUTHORIZED', 'Authentication required', 401));
    await expect(authApi.restoreSession()).resolves.toBe(false);
    expect(clearSession).toHaveBeenCalled();
  });
});
