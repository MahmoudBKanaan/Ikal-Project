import { classNames } from '@shared/ui/class-names';
import { ProgressIndicator } from '@shared/ui/ProgressIndicator/ProgressIndicator';

export type ApplicationStep = Readonly<{
  id: string;
  label: string;
}>;

export type ApplicationStepperProps = {
  className?: string;
  currentStep: number;
  progressLabel: string;
  steps: readonly ApplicationStep[];
};

/**
 * Three-step application progress with accessible current-step announcement (M-017).
 */
export function ApplicationStepper({
  className,
  currentStep,
  progressLabel,
  steps,
}: ApplicationStepperProps) {
  const total = steps.length;
  const clamped = Math.min(Math.max(currentStep, 1), Math.max(total, 1));

  return (
    <div className={classNames('application-stepper', className)}>
      <ProgressIndicator
        currentStep={clamped}
        label={progressLabel}
        totalSteps={total}
        variant="linear"
      />
      <ol className="application-stepper__list">
        {steps.map((step, index) => {
          const stepNumber = index + 1;
          const state =
            stepNumber < clamped ? 'complete' : stepNumber === clamped ? 'current' : 'upcoming';
          return (
            <li
              aria-current={state === 'current' ? 'step' : undefined}
              className={classNames(
                'application-stepper__item',
                `application-stepper__item--${state}`,
              )}
              key={step.id}
            >
              <span className="application-stepper__index" aria-hidden="true">
                {stepNumber}
              </span>
              <span className="application-stepper__label type-label-medium">{step.label}</span>
            </li>
          );
        })}
      </ol>
    </div>
  );
}
