import type {
  ApiError,
  ApiLocale,
  FieldErrorDetail,
} from "@shared/api/contracts/api-response";

import { translate } from "./messages";

export function resolveApiErrorMessage(
  error: ApiError,
  locale: ApiLocale,
): string {
  if (locale === "ar" && error.messageAr !== null) return error.messageAr;
  if (error.message.length > 0) return error.message;
  return translate(locale, "error.unexpected");
}

export function resolveFieldErrorMessage(
  error: FieldErrorDetail,
  locale: ApiLocale,
): string {
  return error.message.length > 0
    ? error.message
    : translate(locale, "validation.invalid");
}
