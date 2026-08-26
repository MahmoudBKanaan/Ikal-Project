import type { ApiError, ApiLocale } from "@shared/api/contracts/api-response";
import type { ErrorSummaryItem } from "@shared/ui/ErrorSummary";
import { recoverFormValues, type RecoveryClassification } from "./recovery";
import {
  validateForm,
  type FormScalar,
  type FormSchema,
  type FormValidationResult,
} from "./schema";
import { mapServerFormErrors, type MappedFormErrors } from "./server-errors";

export interface FormWorkflowDefinition<
  TValues extends Record<string, FormScalar>,
> {
  readonly schema: FormSchema<TValues>;
  readonly fieldIds: { readonly [K in keyof TValues]: string };
  readonly recovery: {
    readonly [K in keyof TValues]: RecoveryClassification;
  };
}

export interface ClientFormErrors {
  readonly fields: Readonly<Record<string, string>>;
  readonly summary: readonly ErrorSummaryItem[];
  readonly businessMessage: null;
}

export type FormWorkflowValidationResult<TValues> =
  | (FormValidationResult<TValues> & { readonly success: true })
  | (FormValidationResult<TValues> & {
      readonly success: false;
      readonly presentation: ClientFormErrors;
    });

export class SchemaFormWorkflow<TValues extends Record<string, FormScalar>> {
  private draft: Partial<TValues> = Object.freeze({});

  constructor(private readonly definition: FormWorkflowDefinition<TValues>) {}

  validate(
    input: Readonly<Record<string, unknown>>,
  ): FormWorkflowValidationResult<TValues> {
    const result = validateForm(this.definition.schema, input);
    if (result.success)
      return Object.freeze({ ...result, success: true as const });
    const fields: Record<string, string> = {};
    const summary: ErrorSummaryItem[] = [];
    for (const [field, message] of Object.entries(result.errors)) {
      if (message === undefined) continue;
      fields[field] = message;
      summary.push({
        fieldId: this.definition.fieldIds[field as keyof TValues],
        message,
      });
    }
    return Object.freeze({
      ...result,
      success: false as const,
      presentation: Object.freeze({
        fields: Object.freeze(fields),
        summary: Object.freeze(summary),
        businessMessage: null,
      } satisfies ClientFormErrors),
    });
  }

  bindServerErrors(error: ApiError, locale: ApiLocale): MappedFormErrors {
    return mapServerFormErrors(error, locale, this.definition.fieldIds);
  }

  preserveDraft(values: TValues): Readonly<Partial<TValues>> {
    this.draft = recoverFormValues(values, this.definition.recovery);
    return this.draft;
  }

  recoverDraft(): Readonly<Partial<TValues>> {
    return this.draft;
  }

  clearDraft(): void {
    this.draft = Object.freeze({});
  }
}
