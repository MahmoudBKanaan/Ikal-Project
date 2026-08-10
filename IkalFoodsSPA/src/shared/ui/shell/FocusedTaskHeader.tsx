import { LanguageSwitch } from '@shared/i18n/LanguageSwitch';
import { classNames } from '@shared/ui/class-names';
import { ProgressIndicator } from '@shared/ui/ProgressIndicator/ProgressIndicator';

import type { ReactNode } from 'react';

export type FocusedTaskHeaderProps = {
  backControl: ReactNode;
  className?: string;
  currentStep?: number;
  progressLabel?: string;
  title: string;
  totalSteps?: number;
};

/**
 * Focused application chrome: back, title, language, optional step progress (M-010).
 * Does not render public bottom navigation.
 */
export function FocusedTaskHeader({
  backControl,
  className,
  currentStep,
  progressLabel,
  title,
  totalSteps,
}: FocusedTaskHeaderProps) {
  const showProgress =
    typeof currentStep === 'number' && typeof totalSteps === 'number' && totalSteps > 0;

  return (
    <>
      <header
        className={classNames('focused-header', 'm3-surface', className)}
        data-surface="navigation"
      >
        {backControl}
        <strong className="type-title-medium">{title}</strong>
        <LanguageSwitch />
      </header>
      {showProgress ? (
        <section
          aria-label={progressLabel ?? title}
          className="application-shell__progress"
        >
          {progressLabel ? <span>{progressLabel}</span> : null}
          <ProgressIndicator
            className="application-shell__progress-value"
            currentStep={currentStep}
            label={progressLabel ?? title}
            totalSteps={totalSteps}
            variant="linear"
          />
        </section>
      ) : null}
    </>
  );
}
