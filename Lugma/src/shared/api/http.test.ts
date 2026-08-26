import { describe, expect, it } from 'vitest';

import { requiresAuthorization } from './request-policy';

describe('requiresAuthorization', () => {
  it('does not load a session for public startup endpoints', () => {
    expect(requiresAuthorization('/api/v1/public/brands/LUQMA')).toBe(false);
    expect(requiresAuthorization('/api/v1/public/mobile-config/LUQMA')).toBe(false);
    expect(requiresAuthorization('/api/v1/auth/register')).toBe(false);
    expect(requiresAuthorization('/api/v1/auth/customer/login')).toBe(false);
    expect(requiresAuthorization('/api/v1/auth/biometric/challenge')).toBe(false);
    expect(requiresAuthorization('/api/v1/auth/biometric/login')).toBe(false);
    expect(requiresAuthorization('/api/v1/auth/biometric/enroll')).toBe(true);
  });

  it('requires a session for customer endpoints', () => {
    expect(requiresAuthorization('/api/v1/customer/profile')).toBe(true);
    expect(requiresAuthorization('/api/v1/auth/session')).toBe(true);
    expect(requiresAuthorization('/api/v1/auth/oauth/google')).toBe(true);
  });
});
