import NetInfo from '@react-native-community/netinfo';
import {
  clearSession,
  loadSession,
  saveSession,
  type SessionCredentials,
} from '@/shared/auth/session-store';
import { runtime } from '@/shared/config/runtime';
import { getLocale } from '@/shared/i18n';
import { ApiError, mapStatus, type ApiErrorCode } from './errors';
import { createIdempotencyKey } from './idempotency';
import { requiresAuthorization } from './request-policy';
import { clearPrivateClientState } from '@/shared/auth/private-state-cleanup';

let refreshInFlight: Promise<SessionCredentials | null> | null = null;
let networkCheckInFlight: Promise<boolean | null> | null = null;
let cachedNetworkState: { connected: boolean; checkedAt: number } | null = null;
const NETWORK_STATE_TTL_MS = 5_000;

async function isNetworkConnected(): Promise<boolean | null> {
  if (
    cachedNetworkState &&
    Date.now() - cachedNetworkState.checkedAt < NETWORK_STATE_TTL_MS
  ) {
    return cachedNetworkState.connected;
  }
  networkCheckInFlight ??= Promise.race([
    NetInfo.fetch().then((state) => state.isConnected ?? null),
    new Promise<null>((resolve) => setTimeout(() => resolve(null), 1_500)),
  ]).finally(() => {
    networkCheckInFlight = null;
  });
  const connected = await networkCheckInFlight;
  if (connected !== null) {
    cachedNetworkState = { connected, checkedAt: Date.now() };
  }
  return connected;
}
let onAuthenticationLost: (() => void) | undefined;
export function setAuthenticationLostHandler(handler: () => void): void {
  onAuthenticationLost = handler;
}

const customerLoginErrorCodes = new Set([
  'security.customer_login.email_not_registered',
  'security.customer_login.username_not_registered',
  'security.customer_login.mobile_not_registered',
  'security.customer_login.wrong_password',
]);

interface ErrorEnvelope {
  error?: {
    code?: string;
    message?: string;
    fieldErrors?: { field: string; code: string; message: string }[];
  } | null;
  meta?: { requestId?: string };
}

async function responseError(response: Response): Promise<ApiError> {
  let envelope: ErrorEnvelope | undefined;
  try {
    envelope = (await response.json()) as ErrorEnvelope;
  } catch {
    /* non-JSON error response */
  }
  const backendCode = envelope?.error?.code;
  const code =
    backendCode && customerLoginErrorCodes.has(backendCode)
      ? (backendCode as ApiErrorCode)
      : mapStatus(response.status);
  return new ApiError(
    code,
    envelope?.error?.message ?? 'Request failed',
    response.status,
    envelope?.meta?.requestId ??
      response.headers.get('x-request-id') ??
      undefined,
    Number(response.headers.get('retry-after')) || undefined,
    backendCode,
    envelope?.error?.fieldErrors ?? [],
  );
}

interface RefreshEnvelope {
  success: boolean;
  data: {
    accessToken?: string;
    refreshToken: string;
    tokenType: 'Local' | 'Bearer';
    accessTokenExpiresAt?: string;
    refreshTokenExpiresAt: string;
  };
}

async function refreshSession(
  current: SessionCredentials,
): Promise<SessionCredentials | null> {
  if (!current.refreshToken) return null;
  const controller = new AbortController();
  const timeout = setTimeout(
    () => controller.abort(),
    runtime.requestTimeoutMs,
  );
  const response = await fetch(`${runtime.apiUrl}/api/v1/auth/refresh`, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      'Accept-Language': getLocale(),
    },
    body: JSON.stringify({ refreshToken: current.refreshToken }),
    signal: controller.signal,
  }).finally(() => clearTimeout(timeout));
  if (!response.ok) return null;
  const envelope = (await response.json()) as RefreshEnvelope;
  if (
    !envelope.success ||
    !envelope.data.accessToken ||
    !envelope.data.accessTokenExpiresAt
  )
    return null;
  const next: SessionCredentials = {
    userId: current.userId,
    accessToken: envelope.data.accessToken,
    refreshToken: envelope.data.refreshToken,
    tokenType: envelope.data.tokenType,
    expiresAt: Date.parse(envelope.data.refreshTokenExpiresAt),
  };
  await saveSession(next);
  return next;
}

async function authorizedHeaders(
  headers?: HeadersInit,
  includeAuthorization = true,
): Promise<Headers> {
  const result = new Headers(headers);
  result.set('Accept', 'application/json');
  if (!result.has('Accept-Language')) {
    result.set('Accept-Language', getLocale());
  }
  if (includeAuthorization) {
    const session = await loadSession();
    if (session?.accessToken)
      result.set(
        'Authorization',
        `${session.tokenType ?? 'Bearer'} ${session.accessToken}`,
      );
  }
  return result;
}

export async function apiRequest<T>(
  path: string,
  init: RequestInit = {},
  retry401 = true,
): Promise<T> {
  if ((await isNetworkConnected()) === false)
    throw new ApiError('OFFLINE', 'No network connection');
  const controller = new AbortController();
  const timeout = setTimeout(
    () => controller.abort(),
    runtime.requestTimeoutMs,
  );
  try {
    const headers = await authorizedHeaders(
      init.headers,
      requiresAuthorization(path),
    );
    const response = await fetch(`${runtime.apiUrl}${path}`, {
      ...init,
      credentials: 'include',
      headers,
      signal: controller.signal,
    });
    if (response.status === 401 && retry401 && requiresAuthorization(path)) {
      const session = await loadSession();
      if (session?.refreshToken) {
        refreshInFlight ??= refreshSession(session).finally(() => {
          refreshInFlight = null;
        });
        if (await refreshInFlight) return apiRequest<T>(path, init, false);
      }
      await Promise.all([clearSession(), clearPrivateClientState()]);
      onAuthenticationLost?.();
      throw new ApiError('UNAUTHORIZED', 'Authentication required', 401);
    }
    if (!response.ok) {
      const error = await responseError(response);
      throw error;
    }
    if (response.status === 204) return undefined as T;
    return (await response.json()) as T;
  } catch (error) {
    if (error instanceof ApiError) throw error;
    if (error instanceof Error && error.name === 'AbortError')
      throw new ApiError('TIMEOUT', 'Request timed out');
    throw new ApiError('BACKEND_UNAVAILABLE', 'Could not connect to backend');
  } finally {
    clearTimeout(timeout);
  }
}

export function jsonBody(
  value: unknown,
): Pick<RequestInit, 'body' | 'headers'> {
  return {
    body: JSON.stringify(value),
    headers: { 'Content-Type': 'application/json' },
  };
}
export function idempotencyHeaders(
  key: string = createIdempotencyKey(),
): HeadersInit {
  return { 'Idempotency-Key': key };
}

export async function downloadBinary(
  path: string,
  init: RequestInit = {},
  retry401 = true,
): Promise<Uint8Array> {
  if ((await isNetworkConnected()) === false)
    throw new ApiError('OFFLINE', 'No network connection');
  const controller = new AbortController();
  const timeout = setTimeout(
    () => controller.abort(),
    runtime.requestTimeoutMs,
  );
  try {
    const headers = await authorizedHeaders(
      init.headers,
      requiresAuthorization(path),
    );
    headers.set('Accept', '*/*');
    const response = await fetch(`${runtime.apiUrl}${path}`, {
      ...init,
      credentials: 'include',
      headers,
      signal: controller.signal,
    });
    if (response.status === 401 && retry401 && requiresAuthorization(path)) {
      const session = await loadSession();
      if (session?.refreshToken) {
        refreshInFlight ??= refreshSession(session).finally(() => {
          refreshInFlight = null;
        });
        if (await refreshInFlight) return downloadBinary(path, init, false);
      }
      await Promise.all([clearSession(), clearPrivateClientState()]);
      onAuthenticationLost?.();
      throw new ApiError('UNAUTHORIZED', 'Authentication required', 401);
    }
    if (!response.ok) {
      throw await responseError(response);
    }
    return new Uint8Array(await response.arrayBuffer());
  } catch (error) {
    if (error instanceof ApiError) throw error;
    if (error instanceof Error && error.name === 'AbortError')
      throw new ApiError('TIMEOUT', 'Request timed out');
    throw new ApiError('BACKEND_UNAVAILABLE', 'Could not connect to backend');
  } finally {
    clearTimeout(timeout);
  }
}
