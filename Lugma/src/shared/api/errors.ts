export type ApiErrorCode =
  | 'OFFLINE'
  | 'TIMEOUT'
  | 'BACKEND_UNAVAILABLE'
  | 'UNAUTHORIZED'
  | 'FORBIDDEN'
  | 'NOT_FOUND'
  | 'CONFLICT'
  | 'VALIDATION'
  | 'RATE_LIMITED'
  | 'SERVER'
  | 'UNKNOWN'
  | 'security.customer_login.email_not_registered'
  | 'security.customer_login.username_not_registered'
  | 'security.customer_login.mobile_not_registered'
  | 'security.customer_login.wrong_password';

export interface ApiFieldError {
  field: string;
  code: string;
  message: string;
}

export class ApiError extends Error {
  constructor(
    public readonly code: ApiErrorCode,
    message: string,
    public readonly status?: number,
    public readonly requestId?: string,
    public readonly retryAfterSeconds?: number,
    public readonly serverCode?: string,
    public readonly fieldErrors: ApiFieldError[] = [],
  ) { super(message); this.name = 'ApiError'; }
}

export function mapStatus(status: number): ApiErrorCode {
  if (status === 401) return 'UNAUTHORIZED'; if (status === 403) return 'FORBIDDEN'; if (status === 404) return 'NOT_FOUND';
  if (status === 409 || status === 412) return 'CONFLICT'; if (status === 422 || status === 400) return 'VALIDATION';
  if (status === 429) return 'RATE_LIMITED'; if (status >= 500) return 'SERVER'; return 'UNKNOWN';
}
