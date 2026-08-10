import {
  bindFormValidationErrors,
  bindValidationFromFailure,
  toReactHookFormErrors,
} from './form-errors';

import type { NormalizedApiError } from './envelope';

describe('X-001 / X-005 form error normalization and associations', () => {
  const validationError: NormalizedApiError = {
    code: 'validation.failed',
    message: 'Validation failed.',
    messageAr: null,
    details: [],
    fieldErrors: [
      {
        field: 'senderName',
        code: 'NotBlank',
        message: 'must not be blank',
        rejectedValue: null,
      },
      {
        field: 'senderEmail',
        code: 'Email',
        message: 'invalid',
        rejectedValue: 'bad',
      },
    ],
  };

  it('normalizes backend constraint codes to catalog message keys', () => {
    const binding = bindFormValidationErrors(validationError);
    expect(binding).not.toBeNull();
    expect(binding?.fieldErrorMap.senderName).toMatchObject({
      field: 'senderName',
      code: 'NotBlank',
      messageKey: 'validation.required',
    });
    expect(binding?.fieldErrorMap.senderEmail).toMatchObject({
      messageKey: 'validation.invalidEmail',
    });
    expect(binding?.preserveSafeDraft).toBe(true);
  });

  it('targets the error summary when multiple fields fail', () => {
    const binding = bindFormValidationErrors(validationError);
    expect(binding?.focusTarget).toBe('summary');
  });

  it('targets the first field when only one field fails', () => {
    const single: NormalizedApiError = {
      ...validationError,
      fieldErrors: [validationError.fieldErrors[0]!],
    };
    const binding = bindFormValidationErrors(single);
    expect(binding?.focusTarget).toBe('senderName');
  });

  it('maps validation failures for form binding and ignores non-validation kinds', () => {
    expect(
      bindValidationFromFailure({
        failureKind: 'validation',
        status: 400,
        error: validationError,
      }),
    ).not.toBeNull();
    expect(
      bindValidationFromFailure({
        failureKind: 'server-error',
        status: 500,
        error: null,
      }),
    ).toBeNull();
  });

  it('exports react-hook-form friendly field error shapes', () => {
    const binding = bindFormValidationErrors(validationError);
    expect(binding).not.toBeNull();
    if (!binding) return;
    expect(toReactHookFormErrors(binding)).toEqual({
      senderName: { type: 'NotBlank', message: 'validation.required' },
      senderEmail: { type: 'Email', message: 'validation.invalidEmail' },
    });
  });

  it('never uses raw backend English messages as the bound i18n key', () => {
    const binding = bindFormValidationErrors(validationError);
    for (const entry of binding?.fieldErrors ?? []) {
      expect(entry.messageKey.startsWith('validation.')).toBe(true);
      expect(entry.messageKey).not.toBe('must not be blank');
    }
  });
});
