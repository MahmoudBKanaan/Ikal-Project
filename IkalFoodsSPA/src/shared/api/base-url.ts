/**
 * Resolves the generated client's `baseUrl` from public runtime configuration.
 *
 * Generated SDK paths already include `/api/v1/public/**`. The client must therefore
 * use an empty base for same-origin Vite proxy mode (`VITE_API_BASE_URL=/`) and only
 * an absolute public origin when the SPA talks to the API cross-origin.
 */
export function resolvePublicApiBaseUrl(apiBaseUrl: string): string {
  const trimmed = apiBaseUrl.trim();
  if (trimmed === '' || trimmed === '/') {
    return '';
  }

  if (trimmed.startsWith('/')) {
    return trimmed.replace(/\/+$/u, '');
  }

  try {
    const url = new URL(trimmed);
    if (!['http:', 'https:'].includes(url.protocol) || url.username || url.password) {
      throw new Error('Invalid public API origin.');
    }
    return url.origin;
  } catch {
    throw new Error(`Invalid public API base URL: ${apiBaseUrl}`);
  }
}
