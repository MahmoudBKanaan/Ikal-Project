import { Button, type ButtonProps } from '@shared/ui/Button/Button';
import { classNames } from '@shared/ui/class-names';
import { useEffect, useRef } from 'react';

export type SubmitButtonProps = Omit<ButtonProps, 'type'> & {
  /** When true, shows loading and blocks additional clicks (M-018). */
  submitting?: boolean;
};

/**
 * Duplicate-safe submit control: disabled while submitting, no double fire (M-018).
 */
export function SubmitButton({
  children,
  className,
  disabled = false,
  fullWidth = true,
  onClick,
  submitting = false,
  variant = 'filled',
  ...rest
}: SubmitButtonProps) {
  const clickLockRef = useRef(false);

  useEffect(() => {
    if (!submitting) clickLockRef.current = false;
  }, [submitting]);

  return (
    <Button
      {...rest}
      className={classNames('submit-button', className)}
      disabled={disabled || submitting}
      fullWidth={fullWidth}
      loading={submitting}
      onClick={(event) => {
        if (submitting || clickLockRef.current) {
          event.preventDefault();
          return;
        }
        clickLockRef.current = true;
        onClick?.(event);
      }}
      type="submit"
      variant={variant}
    >
      {children}
    </Button>
  );
}
