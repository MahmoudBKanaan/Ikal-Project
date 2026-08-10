import { classNames } from '@shared/ui/class-names';
import { useId } from 'react';

import type { InputHTMLAttributes, ReactNode } from 'react';

export type CheckboxProps = Omit<
  InputHTMLAttributes<HTMLInputElement>,
  'type' | 'children' | 'className'
> & {
  className?: string;
  /** Full clickable label content; never rely on placeholder-only labeling. */
  label: ReactNode;
  description?: ReactNode;
  errorText?: string;
};

/** Explicitly labelled checkbox for consents and binary choices (M-008). */
export function Checkbox({
  className,
  description,
  disabled,
  errorText,
  id,
  label,
  ...inputProps
}: CheckboxProps) {
  const generatedId = useId();
  const controlId = id ?? generatedId;
  const descriptionId = description ? `${controlId}-description` : undefined;
  const errorId = errorText ? `${controlId}-error` : undefined;
  const describedBy = [errorId, descriptionId].filter(Boolean).join(' ') || undefined;

  return (
    <div
      className={classNames('m3-checkbox', errorText && 'm3-checkbox--invalid', className)}
      data-disabled={disabled ? true : undefined}
    >
      <div className="m3-checkbox__row">
        <input
          {...inputProps}
          aria-describedby={describedBy}
          aria-invalid={errorText ? true : undefined}
          className="m3-checkbox__input"
          disabled={disabled}
          id={controlId}
          type="checkbox"
        />
        <label className="m3-checkbox__label" htmlFor={controlId}>
          {label}
        </label>
      </div>
      {description ? (
        <p className="m3-checkbox__description" id={descriptionId}>
          {description}
        </p>
      ) : null}
      {errorText ? (
        <p className="m3-checkbox__error" id={errorId} role="alert">
          {errorText}
        </p>
      ) : null}
    </div>
  );
}
