/**
 * Y-013: Safe local debug logging for the Public SPA.
 * Never accepts free-text bodies, signed URLs, tokens, or applicant/contact PII fields.
 * Prefer recordApiDiagnostic for operational traces; use this only for rare DEV console markers.
 */

const FORBIDDEN_KEY_PATTERN =
  /^(body|payload|data|message|messageBody|coverLetter|senderName|senderEmail|senderPhone|applicantName|applicantEmail|applicantPhone|captchaToken|completionToken|uploadUrl|signedUrl|authorization|cookie|password|token|fileBytes|cvBytes)$/iu;

const FORBIDDEN_VALUE_PATTERN =
  /(https?:\/\/[^\s]+[?&](X-Amz-|Signature=|token=))|([a-z0-9._%+-]+@[a-z0-9.-]+\.[a-z]{2,})|(\+?966\d{8,})/iu;

export type SafeDebugMeta = Readonly<Record<string, string | number | boolean | undefined | null>>;

function isPlainSafeMeta(meta: unknown): meta is SafeDebugMeta {
  if (typeof meta !== 'object' || meta === null || Array.isArray(meta)) return false;
  for (const [key, value] of Object.entries(meta)) {
    if (FORBIDDEN_KEY_PATTERN.test(key)) return false;
    if (value === undefined || value === null) continue;
    const type = typeof value;
    if (type !== 'string' && type !== 'number' && type !== 'boolean') return false;
    if (type === 'string' && FORBIDDEN_VALUE_PATTERN.test(value as string)) return false;
  }
  return true;
}

/**
 * Returns a frozen copy of meta with only primitive safe fields, or null if unsafe.
 */
export function sanitizeSafeDebugMeta(meta: unknown): SafeDebugMeta | null {
  if (!isPlainSafeMeta(meta)) return null;
  const cleaned: Record<string, string | number | boolean | null> = {};
  for (const [key, value] of Object.entries(meta)) {
    if (value === undefined) continue;
    cleaned[key] = value;
  }
  return Object.freeze(cleaned);
}

/**
 * DEV-only console debug that refuses PII-shaped payloads.
 * No-op in production builds and when meta is unsafe.
 */
export function safeDebugLog(label: string, meta?: unknown): void {
  if (!import.meta.env.DEV) return;
  if (typeof label !== 'string' || !label.trim() || label.length > 80) return;
  if (FORBIDDEN_VALUE_PATTERN.test(label)) return;

  if (meta === undefined) {
     
    console.debug(`[ikal-public] ${label}`);
    return;
  }

  const safe = sanitizeSafeDebugMeta(meta);
  if (!safe) return;
   
  console.debug(`[ikal-public] ${label}`, safe);
}
