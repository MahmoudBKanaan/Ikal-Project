import { classNames } from '@shared/ui/class-names';
import { useId } from 'react';

import type { ButtonHTMLAttributes, ReactNode } from 'react';

export type SwitchProps = Omit<
  ButtonHTMLAttributes<HTMLButtonElement>,
  'children' | 'className' | 'role' | 'type'
> & {
  checked: boolean;
  className?: string;
  description?: ReactNode;
  label: ReactNode;
  onCheckedChange?: (checked: boolean) => void;
};

/** Accessible switch with an explicit visible label (M-008). */
export function Switch({
  checked,
  className,
  description,
  disabled,
  id,
  label,
  onCheckedChange,
  ...buttonProps
}: SwitchProps) {
  const generatedId = useId();
  const controlId = id ?? generatedId;
  const labelId = `${controlId}-label`;
  const descriptionId = description ? `${controlId}-description` : undefined;

  return (
    <div
      className={classNames('m3-switch', className)}
      data-checked={checked ? true : undefined}
      data-disabled={disabled ? true : undefined}
    >
      <div className="m3-switch__row">
        <button
          {...buttonProps}
          aria-checked={checked}
          aria-describedby={descriptionId}
          aria-labelledby={labelId}
          className="m3-switch__control m3-state-layer"
          disabled={disabled}
          id={controlId}
          onClick={() => {
            if (disabled) return;
            onCheckedChange?.(!checked);
          }}
          role="switch"
          type="button"
        >
          <span aria-hidden="true" className="m3-switch__track">
            <span className="m3-switch__thumb" />
          </span>
        </button>
        <span className="m3-switch__label" id={labelId}>
          {label}
        </span>
      </div>
      {description ? (
        <p className="m3-switch__description" id={descriptionId}>
          {description}
        </p>
      ) : null}
    </div>
  );
}
