/** Headers the native stack must calculate itself and must not be copied from the grant. */
const NATIVE_MANAGED_HEADERS = new Set(['content-length']);

export function headersForBinaryUpload(
  requiredHeaders: Record<string, string> = {},
): Record<string, string> {
  const headers: Record<string, string> = {};
  for (const [name, value] of Object.entries(requiredHeaders)) {
    if (!name || value == null || NATIVE_MANAGED_HEADERS.has(name.toLowerCase())) {
      continue;
    }
    headers[name] = value;
  }
  return headers;
}
