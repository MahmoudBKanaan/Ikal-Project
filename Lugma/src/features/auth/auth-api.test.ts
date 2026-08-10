import { beforeEach, describe, expect, it, vi } from 'vitest';
import { apiRequest } from '@/shared/api/http';
import { saveSession } from '@/shared/auth/session-store';
import { authApi } from './auth-api';

vi.mock('@/shared/api/http', () => ({
  apiRequest: vi.fn(),
  jsonBody: (body: unknown) => ({ body: JSON.stringify(body), headers: { 'Content-Type': 'application/json' } }),
}));
vi.mock('@/shared/auth/session-store', () => ({
  createCookieSession: (userId: string) => ({ userId, expiresAt: 123 }),
  saveSession: vi.fn(),
}));

describe('authApi backend contract', () => {
  beforeEach(() => { vi.mocked(apiRequest).mockReset(); vi.mocked(saveSession).mockReset(); });

  it('posts registration to the implemented backend route and unwraps the envelope', async () => {
    const data = { userId: 'user', customerId: 'customer', userType: 'CUSTOMER' as const, customerStatus: 'ACTIVE', emailVerificationRequired: true };
    vi.mocked(apiRequest).mockResolvedValue({ success: true, data });
    await expect(authApi.register({ displayName: 'Customer', phone: '+966551234567', email: 'c@example.test', password: 'safe-password-123' })).resolves.toEqual(data);
    expect(apiRequest).toHaveBeenCalledWith('/api/v1/auth/register', expect.objectContaining({ method: 'POST', body: expect.any(String) }));
  });

  it('uses the customer login and password-reset routes', async () => {
    vi.mocked(apiRequest).mockResolvedValueOnce({ success: true, data: { userId: 'user', customerId: 'customer', ikalCompanyId: 'ikal', passwordResetRequired: false } });
    await authApi.login('c@example.test', 'safe-password-123');
    expect(apiRequest).toHaveBeenLastCalledWith('/api/v1/auth/customer/login', expect.objectContaining({ method: 'POST' }));
    expect(saveSession).toHaveBeenCalledWith({ userId: 'user', expiresAt: 123 });
    vi.mocked(apiRequest).mockResolvedValueOnce({ success: true, data: { accepted: true } });
    await authApi.requestPasswordReset('c@example.test');
    expect(apiRequest).toHaveBeenLastCalledWith('/api/v1/auth/password-reset/request', expect.objectContaining({ method: 'POST' }));
  });
});
