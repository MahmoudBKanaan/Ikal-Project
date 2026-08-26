import type {
  ApiError,
  ApiLocale,
  FieldErrorDetail,
} from "@shared/api/contracts/api-response";
import {
  mapBackendError,
  mapBackendFieldError,
  type FieldUiErrorKind,
  type UiErrorKind,
} from "@shared/api/errors/backend-error-map";

import { translate } from "./messages";

export function resolveApiErrorMessage(
  error: ApiError,
  locale: ApiLocale,
): string {
  const keys: Record<UiErrorKind, Parameters<typeof translate>[1]> = {
    validation: "error.validation",
    "optimistic-conflict": "error.conflict",
    permission: "error.permission",
    "not-found": "error.notFound",
    session: "error.session",
    "rate-limit": "error.rateLimit",
    provider: "error.provider",
    "business-rule": "error.businessRule",
    unexpected: "error.unexpected",
  };
  return translate(locale, keys[mapBackendError(error).kind]);
}

export function resolveFieldErrorMessage(
  error: FieldErrorDetail,
  locale: ApiLocale,
): string {
  const keys: Record<FieldUiErrorKind, Parameters<typeof translate>[1]> = {
    required: "validation.required",
    invalid: "validation.invalid",
    format: "validation.format",
    range: "validation.range",
    duplicate: "validation.duplicate",
    conflict: "validation.conflict",
  };
  return translate(locale, keys[mapBackendFieldError(error).kind]);
}
