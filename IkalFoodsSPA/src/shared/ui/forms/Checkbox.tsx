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
  /** Use when label content includes a link or another interactive element. */
  interactiveLabel?: boolean;
};

/** Explicitly labelled checkbox for consents and binary choices (M-008). */
export function Checkbox({
  className,
  description,
  disabled,
  errorText,
  id,
  interactiveLabel = false,
  label,
  ...inputProps
}: CheckboxProps) {
  const generatedId = useId();
  const controlId = id ?? generatedId;
  const descriptionId = description ? `${controlId}-description` : undefined;
  const errorId = errorText ? `${controlId}-error` : undefined;
  const labelId = interactiveLabel ? `${controlId}-label` : undefined;
  const describedBy = [errorId, descriptionId].filter(Boolean).join(' ') || undefined;

  return (
    <div
      className={classNames('m3-checkbox', errorText && 'm3-checkbox--invalid', className)}
      data-disabled={disabled ? true : undefined}
    >
      <div
        className="m3-checkbox__row"
        onClick={(event) => {
          if (!interactiveLabel || disabled) return;
          const target = event.target;
          if (target instanceof Element && target.closest('a, button, input, select, textarea')) {
            return;
          }
          event.currentTarget.querySelector<HTMLInputElement>('input')?.click();
        }}
      >
        <input
          {...inputProps}
          aria-describedby={describedBy}
          aria-invalid={errorText ? true : undefined}
          aria-labelledby={labelId}
          className="m3-checkbox__input"
          disabled={disabled}
          id={controlId}
          type="checkbox"
        />
        {interactiveLabel ? (
          <div className="m3-checkbox__label" id={labelId}>
            {label}
          </div>
        ) : (
          <label className="m3-checkbox__label" htmlFor={controlId}>
            {label}
          </label>
        )}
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
