export function requiresAuthorization(path: string): boolean {
  return !path.startsWith('/api/v1/public/') && !path.startsWith('/api/v1/auth/');
}
