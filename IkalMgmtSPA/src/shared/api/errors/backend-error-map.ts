import type { ApiError, FieldErrorDetail } from "../contracts/api-response";

export type UiErrorKind =
  | "validation"
  | "optimistic-conflict"
  | "permission"
  | "not-found"
  | "session"
  | "rate-limit"
  | "provider"
  | "business-rule"
  | "unexpected";

export type FieldUiErrorKind =
  "required" | "invalid" | "format" | "range" | "duplicate" | "conflict";

export interface TypedUiError {
  readonly kind: UiErrorKind;
  readonly backendCode: string;
  readonly fieldErrors: readonly TypedFieldUiError[];
}

export interface TypedFieldUiError {
  readonly kind: FieldUiErrorKind;
  readonly backendCode: string;
  readonly field: string;
  readonly rejectedValue: unknown;
}

function canonicalCode(code: string): string {
  return code.trim().toUpperCase().replaceAll("-", "_").replaceAll(".", "_");
}

const apiKinds = Object.freeze(
  new Map<string, UiErrorKind>([
    ["VALIDATION_FAILED", "validation"],
    ["VALIDATION_ERROR", "validation"],
    ["OPTIMISTIC_LOCK_CONFLICT", "optimistic-conflict"],
    ["VERSION_CONFLICT", "optimistic-conflict"],
    ["FORBIDDEN", "permission"],
    ["ACCESS_DENIED", "permission"],
    ["NOT_FOUND", "not-found"],
    ["UNAUTHORIZED", "session"],
    ["SESSION_REVOKED", "session"],
    ["RATE_LIMITED", "rate-limit"],
    ["PROVIDER_UNAVAILABLE", "provider"],
    ["INTEGRATION_FAILURE", "provider"],
    ["BUSINESS_RULE_VIOLATION", "business-rule"],
    ["INVALID_STATE_TRANSITION", "business-rule"],
  ]),
);

const fieldKinds = Object.freeze(
  new Map<string, FieldUiErrorKind>([
    ["REQUIRED", "required"],
    ["INVALID", "invalid"],
    ["INVALID_VALUE", "invalid"],
    ["INVALID_FORMAT", "format"],
    ["OUT_OF_RANGE", "range"],
    ["TOO_SHORT", "range"],
    ["TOO_LONG", "range"],
    ["DUPLICATE", "duplicate"],
    ["ALREADY_EXISTS", "duplicate"],
    ["CONFLICT", "conflict"],
  ]),
);

export function mapBackendFieldError(
  error: FieldErrorDetail,
): TypedFieldUiError {
  return Object.freeze({
    kind: fieldKinds.get(canonicalCode(error.code)) ?? "invalid",
    backendCode: error.code,
    field: error.field,
    rejectedValue: error.rejectedValue,
  });
}

export function mapBackendError(error: ApiError): TypedUiError {
  return Object.freeze({
    kind: apiKinds.get(canonicalCode(error.code)) ?? "unexpected",
    backendCode: error.code,
    fieldErrors: Object.freeze(error.fieldErrors.map(mapBackendFieldError)),
  });
}
