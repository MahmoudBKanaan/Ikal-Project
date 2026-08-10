import { classNames } from '@shared/ui/class-names';
import { useId } from 'react';

import type { FieldSupportProps } from './field-types';
import type { ReactNode } from 'react';

type FieldShellProps = FieldSupportProps & {
  children: (ids: {
    controlId: string;
    describedBy: string | undefined;
    labelId: string;
  }) => ReactNode;
  controlClassName?: string;
  /**
   * Use a non-label element when the control is a composite (radiogroup) labelled via
   * aria-labelledby rather than htmlFor.
   */
  labelAsGroup?: boolean;
};

/**
 * Shared filled-field chrome: explicit label, helper/error, no persistent outline border.
 */
export function FieldShell({
  children,
  className,
  controlClassName,
  disabled = false,
  errorText,
  helperText,
  id,
  label,
  labelAsGroup = false,
  optional = false,
}: FieldShellProps) {
  const generatedId = useId();
  const controlId = id ?? generatedId;
  const labelId = `${controlId}-label`;
  const helperId = `${controlId}-helper`;
  const errorId = `${controlId}-error`;
  const invalid = Boolean(errorText);
  const describedBy = [errorText ? errorId : undefined, helperText ? helperId : undefined]
    .filter(Boolean)
    .join(' ') || undefined;

  return (
    <div
      className={classNames('m3-field', invalid && 'm3-field--invalid', className)}
      data-disabled={disabled || undefined}
      data-invalid={invalid || undefined}
    >
      {labelAsGroup ? (
        <div className="m3-field__label" id={labelId}>
          <span>{label}</span>
          {optional ? <span className="m3-field__optional"> · optional</span> : null}
        </div>
      ) : (
        <label className="m3-field__label" htmlFor={controlId} id={labelId}>
          <span>{label}</span>
          {optional ? <span className="m3-field__optional"> · optional</span> : null}
        </label>
      )}
      <div className={classNames('m3-field__control-wrap', controlClassName)}>
        {children({ controlId, describedBy, labelId })}
        <span aria-hidden="true" className="m3-field__indicator" />
      </div>
      {errorText ? (
        <p className="m3-field__error" id={errorId} role="alert">
          {errorText}
        </p>
      ) : helperText ? (
        <p className="m3-field__helper" id={helperId}>
          {helperText}
        </p>
      ) : (
        <p className="m3-field__helper" />
      )}
    </div>
  );
}
