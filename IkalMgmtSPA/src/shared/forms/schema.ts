import { normalizeUserText } from "@shared/localization/unicode-text";

export type FormScalar = string | boolean | null;

export type FormFieldSchema =
  | {
      readonly kind: "string";
      readonly nullable: boolean;
      readonly minimumCodePoints?: number;
      readonly maximumCodePoints: number;
      readonly normalize?: boolean;
      readonly format?: "email";
    }
  | {
      readonly kind: "enum";
      readonly nullable: boolean;
      readonly values: readonly string[];
    }
  | {
      readonly kind: "boolean";
      readonly nullable: boolean;
    };

export type FormSchema<T extends Record<string, FormScalar>> = {
  readonly [K in keyof T]: FormFieldSchema;
};

export interface FormValidationResult<T> {
  readonly success: boolean;
  readonly values: Partial<T>;
  readonly errors: Readonly<Partial<Record<keyof T, string>>>;
}

export function validateForm<T extends Record<string, FormScalar>>(
  schema: FormSchema<T>,
  input: Readonly<Record<string, unknown>>,
): FormValidationResult<T> {
  const values: Partial<T> = {};
  const errors: Partial<Record<keyof T, string>> = {};
  for (const key of Object.keys(schema) as (keyof T)[]) {
    const field = schema[key];
    const value = input[String(key)];
    if (value === null) {
      if (field.nullable) values[key] = null as T[keyof T];
      else errors[key] = "This field is required.";
      continue;
    }
    if (field.kind === "boolean") {
      if (typeof value === "boolean") values[key] = value as T[keyof T];
      else errors[key] = "Expected a boolean value.";
      continue;
    }
    if (typeof value !== "string") {
      errors[key] = "Expected a text value.";
      continue;
    }
    if (field.kind === "enum") {
      if (field.values.includes(value)) values[key] = value as T[keyof T];
      else errors[key] = "Select a value supplied by the server contract.";
      continue;
    }
    try {
      const normalized = normalizeUserText(value, field.maximumCodePoints);
      const checked = field.normalize === false ? value : normalized.value;
      if (!field.nullable && checked.length === 0) {
        errors[key] = "This field is required.";
        continue;
      }
      if (
        field.minimumCodePoints !== undefined &&
        Array.from(checked).length < field.minimumCodePoints
      ) {
        errors[key] =
          `Must contain at least ${String(field.minimumCodePoints)} characters.`;
        continue;
      }
      if (
        field.format === "email" &&
        !/^[^\s@]+@[^\s@]+\.[^\s@]+$/u.test(checked)
      ) {
        errors[key] = "Enter a valid email address.";
        continue;
      }
      values[key] = checked as T[keyof T];
    } catch (error) {
      errors[key] =
        error instanceof RangeError
          ? `Must not exceed ${String(field.maximumCodePoints)} characters.`
          : "Contains unsupported control characters.";
    }
  }
  return Object.freeze({
    success: Object.keys(errors).length === 0,
    values: Object.freeze(values),
    errors: Object.freeze(errors),
  });
}
