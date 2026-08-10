import { Icon } from '@shared/ui/Icon/Icon';

import { FieldShell } from './FieldShell';

import type { FieldSupportProps } from './field-types';
import type { SelectHTMLAttributes } from 'react';

export type SelectOption = Readonly<{
  label: string;
  value: string;
  disabled?: boolean;
}>;

export type SelectProps = FieldSupportProps &
  Omit<SelectHTMLAttributes<HTMLSelectElement>, 'className' | 'disabled' | 'id'> & {
    options: readonly SelectOption[];
    placeholder?: string;
  };

/** Accessible native select with filled M3 styling and no outline border (M-007). */
export function Select({
  className,
  disabled,
  errorText,
  helperText,
  id,
  label,
  optional,
  options,
  placeholder,
  ...selectProps
}: SelectProps) {
  return (
    <FieldShell
      className={className}
      controlClassName="m3-field__control-wrap--select"
      disabled={disabled}
      errorText={errorText}
      helperText={helperText}
      id={id}
      label={label}
      optional={optional}
    >
      {({ controlId, describedBy }) => (
        <>
          <select
            {...selectProps}
            aria-describedby={describedBy}
            aria-invalid={errorText ? true : undefined}
            className="m3-field__control m3-field__control--select"
            disabled={disabled}
            id={controlId}
          >
            {placeholder ? (
              <option disabled value="">
                {placeholder}
              </option>
            ) : null}
            {options.map((option) => (
              <option disabled={option.disabled} key={option.value} value={option.value}>
                {option.label}
              </option>
            ))}
          </select>
          <Icon className="m3-field__select-chevron" decorative name="chevron" />
        </>
      )}
    </FieldShell>
  );
}
