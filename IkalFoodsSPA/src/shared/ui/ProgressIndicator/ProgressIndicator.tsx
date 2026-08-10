import { classNames } from '@shared/ui/class-names';

import type { CSSProperties } from 'react';

export type ProgressIndicatorProps = {
  className?: string;
  /** Accessible name for the progressbar. */
  label: string;
  /** 0–100 determinate value; omit for indeterminate. */
  value?: number;
  /** Step style: current step of total for multi-step flows. */
  currentStep?: number;
  totalSteps?: number;
  variant?: 'linear' | 'circular';
};

/**
 * Linear or circular progress with accessible naming (M-009).
 * Step mode sets aria-valuenow to the current step.
 */
export function ProgressIndicator({
  className,
  currentStep,
  label,
  totalSteps,
  value,
  variant = 'linear',
}: ProgressIndicatorProps) {
  const step = typeof currentStep === 'number' ? currentStep : undefined;
  const total = typeof totalSteps === 'number' && totalSteps > 0 ? totalSteps : undefined;
  const isStepMode = step !== undefined && total !== undefined;
  const determinate = typeof value === 'number' || isStepMode;
  const valueNow = isStepMode
    ? step
    : typeof value === 'number'
      ? Math.min(100, Math.max(0, value))
      : undefined;
  const valueMax = isStepMode ? total : 100;
  const valueMin = isStepMode ? 1 : 0;
  let percent: number | undefined;
  if (isStepMode) {
    percent = (step / total) * 100;
  } else if (typeof value === 'number') {
    percent = Math.min(100, Math.max(0, value));
  }

  if (variant === 'circular') {
    return (
      <div
        aria-label={label}
        aria-valuemax={determinate ? valueMax : undefined}
        aria-valuemin={determinate ? valueMin : undefined}
        aria-valuenow={determinate ? valueNow : undefined}
        className={classNames(
          'm3-circular-progress',
          !determinate && 'm3-circular-progress--indeterminate',
          className,
        )}
        role="progressbar"
      >
        <span aria-hidden="true" className="m3-circular-progress__spinner" />
      </div>
    );
  }

  return (
    <div
      aria-label={label}
      aria-valuemax={determinate ? valueMax : undefined}
      aria-valuemin={determinate ? valueMin : undefined}
      aria-valuenow={determinate ? valueNow : undefined}
      className={classNames(
        'm3-linear-progress',
        !determinate && 'm3-linear-progress--indeterminate',
        className,
      )}
      role="progressbar"
      style={
        percent === undefined
          ? undefined
          : ({ ['--ikal-progress-value']: `${String(percent)}%` } as CSSProperties)
      }
    >
      <span className="m3-linear-progress__indicator" />
    </div>
  );
}
