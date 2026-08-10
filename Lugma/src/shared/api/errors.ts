export type ApiErrorCode = 'OFFLINE' | 'TIMEOUT' | 'UNAUTHORIZED' | 'FORBIDDEN' | 'NOT_FOUND' | 'CONFLICT' | 'VALIDATION' | 'RATE_LIMITED' | 'SERVER' | 'UNKNOWN';

export class ApiError extends Error {
  constructor(public readonly code: ApiErrorCode, message: string, public readonly status?: number, public readonly requestId?: string, public readonly retryAfterSeconds?: number) { super(message); this.name = 'ApiError'; }
}

export function mapStatus(status: number): ApiErrorCode {
  if (status === 401) return 'UNAUTHORIZED'; if (status === 403) return 'FORBIDDEN'; if (status === 404) return 'NOT_FOUND';
  if (status === 409 || status === 412) return 'CONFLICT'; if (status === 422 || status === 400) return 'VALIDATION';
  if (status === 429) return 'RATE_LIMITED'; if (status >= 500) return 'SERVER'; return 'UNKNOWN';
}
