import { FieldShell } from './FieldShell';

import type { FieldSupportProps } from './field-types';
import type { InputHTMLAttributes } from 'react';

export type FilledFieldProps = FieldSupportProps &
  Omit<InputHTMLAttributes<HTMLInputElement>, 'className' | 'disabled' | 'id'>;

/** M3 filled text input without a persistent outline border (M-007). */
export function FilledField({
  className,
  disabled,
  errorText,
  helperText,
  id,
  label,
  optional,
  type = 'text',
  ...inputProps
}: FilledFieldProps) {
  return (
    <FieldShell
      className={className}
      disabled={disabled}
      errorText={errorText}
      helperText={helperText}
      id={id}
      label={label}
      optional={optional}
    >
      {({ controlId, describedBy }) => (
        <input
          {...inputProps}
          aria-describedby={describedBy}
          aria-invalid={errorText ? true : undefined}
          className="m3-field__control"
          disabled={disabled}
          id={controlId}
          type={type}
        />
      )}
    </FieldShell>
  );
}
