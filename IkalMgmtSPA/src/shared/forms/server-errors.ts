import type { ApiError, ApiLocale } from "@shared/api/contracts/api-response";
import {
  resolveApiErrorMessage,
  resolveFieldErrorMessage,
} from "@shared/localization/error-messages";
import type { ErrorSummaryItem } from "@shared/ui/ErrorSummary";

export interface MappedFormErrors {
  readonly fields: Readonly<Record<string, string>>;
  readonly summary: readonly ErrorSummaryItem[];
  readonly businessMessage: string | null;
}

export function mapServerFormErrors(
  error: ApiError,
  locale: ApiLocale,
  fieldIds: Readonly<Record<string, string>>,
): MappedFormErrors {
  const fields: Record<string, string> = {};
  const summary: ErrorSummaryItem[] = [];
  for (const fieldError of error.fieldErrors) {
    const fieldId = fieldIds[fieldError.field];
    if (fieldId === undefined) continue;
    const message = resolveFieldErrorMessage(fieldError, locale);
    fields[fieldError.field] = message;
    summary.push({ fieldId, message });
  }
  const businessMessage =
    error.fieldErrors.length === 0
      ? resolveApiErrorMessage(error, locale)
      : null;
  return Object.freeze({
    fields: Object.freeze(fields),
    summary: Object.freeze(summary),
    businessMessage,
  });
}
