import { FieldShell } from './FieldShell';

import type { FieldSupportProps } from './field-types';
import type { TextareaHTMLAttributes } from 'react';

export type FilledTextAreaProps = FieldSupportProps &
  Omit<TextareaHTMLAttributes<HTMLTextAreaElement>, 'className' | 'disabled' | 'id'>;

/** M3 filled multiline control without a persistent outline border (M-007). */
export function FilledTextArea({
  className,
  disabled,
  errorText,
  helperText,
  id,
  label,
  optional,
  rows = 4,
  ...textAreaProps
}: FilledTextAreaProps) {
  return (
    <FieldShell
      className={className}
      controlClassName="m3-field__control-wrap--textarea"
      disabled={disabled}
      errorText={errorText}
      helperText={helperText}
      id={id}
      label={label}
      optional={optional}
    >
      {({ controlId, describedBy }) => (
        <textarea
          {...textAreaProps}
          aria-describedby={describedBy}
          aria-invalid={errorText ? true : undefined}
          className="m3-field__control m3-field__control--textarea"
          disabled={disabled}
          id={controlId}
          rows={rows}
        />
      )}
    </FieldShell>
  );
}
