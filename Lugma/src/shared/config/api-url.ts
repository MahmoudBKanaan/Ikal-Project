export const DEFAULT_API_URL = 'http://127.0.0.1:8080';

const LOOPBACK_HOSTS = new Set(['127.0.0.1', 'localhost']);

export function normalizeApiUrl(configured: unknown): string {
  const value = typeof configured === 'string' && configured.trim() ? configured.trim() : DEFAULT_API_URL;
  return value.replace(/\/$/, '');
}

export function isLoopbackApiUrl(url: unknown): boolean {
  if (typeof url !== 'string') return false;
  try {
    const parsed = new URL(url);
    return LOOPBACK_HOSTS.has(parsed.hostname);
  } catch {
    return LOOPBACK_HOSTS.has(url.trim());
  }
}

export function inferBackendUrlFromHostUri(hostUri: unknown, port = 8080): string | null {
  if (typeof hostUri !== 'string') return null;
  const host = hostUri.trim().split(':')[0];
  if (!host || LOOPBACK_HOSTS.has(host)) return null;
  return `http://${host}:${port}`;
}
