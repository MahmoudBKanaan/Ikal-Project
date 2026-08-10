import { runtimeConfig } from '@shared/config/runtime-config';

export type ApiDiagnosticPhase = 'error' | 'request' | 'response';

export type SafeApiDiagnosticInput = Readonly<{
  durationMs?: number;
  operationName: string;
  phase: ApiDiagnosticPhase;
  requestId?: string;
  status?: number;
}>;

export type SafeApiDiagnostic = Readonly<
  SafeApiDiagnosticInput & {
    id: string;
    occurredAt: string;
  }
>;

const maximumEntries = 50;
const allowedOperationNames = new Set([
  'application.render',
  'captcha.dev-mode',
  'complete',
  'create',
  'get',
  'getBrand',
  'getBrandMenu',
  'getLegalDocument',
  'getMenuItem',
  'getPage',
  'list',
  'listBrands',
  'route.render',
  'submit',
  'submit_1',
]);
const requestIdPattern =
  /^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i;
const listeners = new Set<() => void>();
let entries: readonly SafeApiDiagnostic[] = [];

function notify() {
  listeners.forEach((listener) => {
    listener();
  });
}

/**
 * Y-013 / L-017: records only allowlisted operation metadata.
 * Extra properties on the input object (body, signedUrl, tokens, PII) are never copied.
 */
export function recordApiDiagnostic(input: SafeApiDiagnosticInput): void {
  if (!import.meta.env.DEV || !runtimeConfig.apiDiagnosticsEnabled) return;
  if (!allowedOperationNames.has(input.operationName)) return;
  if (input.requestId && !requestIdPattern.test(input.requestId)) return;

  // Explicit field pick — never Object.assign the whole input.
  const safeEntry: SafeApiDiagnostic = Object.freeze({
    durationMs:
      typeof input.durationMs === 'number' && Number.isFinite(input.durationMs)
        ? Math.max(0, Math.round(input.durationMs))
        : undefined,
    id: crypto.randomUUID(),
    occurredAt: new Date().toISOString(),
    operationName: input.operationName,
    phase: input.phase,
    requestId: input.requestId,
    status:
      typeof input.status === 'number' && Number.isInteger(input.status) ? input.status : undefined,
  });
  entries = Object.freeze([safeEntry, ...entries].slice(0, maximumEntries));
  notify();
}

export function clearApiDiagnostics(): void {
  entries = [];
  notify();
}

export function getApiDiagnosticsSnapshot(): readonly SafeApiDiagnostic[] {
  return entries;
}

export function subscribeToApiDiagnostics(listener: () => void): () => void {
  listeners.add(listener);
  return () => {
    listeners.delete(listener);
  };
}
