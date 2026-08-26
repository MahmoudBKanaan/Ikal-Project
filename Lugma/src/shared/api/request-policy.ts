const ANONYMOUS_AUTH_ENDPOINTS = new Set([
  '/api/v1/auth/register',
  '/api/v1/auth/customer/login',
  '/api/v1/auth/login',
  '/api/v1/auth/otp/request',
  '/api/v1/auth/otp/verify',
  '/api/v1/auth/otp/whatsapp/request',
  '/api/v1/auth/otp/whatsapp/verify',
  '/api/v1/auth/password-reset/request',
  '/api/v1/auth/password-reset/confirm',
  '/api/v1/auth/refresh',
  '/api/v1/auth/logout',
  '/api/v1/auth/biometric/challenge',
  '/api/v1/auth/biometric/login',
]);

export function requiresAuthorization(path: string): boolean {
  const pathname = path.split('?', 1)[0] ?? path;
  return !pathname.startsWith('/api/v1/public/') && !ANONYMOUS_AUTH_ENDPOINTS.has(pathname);
}
