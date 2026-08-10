import { classNames } from '@shared/ui/class-names';
import { useEffect, useRef } from 'react';

export type FormErrorSummaryItem = Readonly<{
  id: string;
  fieldId: string;
  message: string;
}>;

export type FormErrorSummaryProps = {
  className?: string;
  errors: readonly FormErrorSummaryItem[];
  title: string;
  /** When true (default), focus the summary after mount/update when errors exist. */
  autoFocus?: boolean;
};

/**
 * Accessible form error summary that receives focus after failed submit (M-018).
 */
export function FormErrorSummary({
  autoFocus = true,
  className,
  errors,
  title,
}: FormErrorSummaryProps) {
  const ref = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!autoFocus || errors.length === 0) return;
    ref.current?.focus();
  }, [autoFocus, errors]);

  if (errors.length === 0) return null;

  return (
    <div
      aria-labelledby="form-error-summary-title"
      className={classNames('form-error-summary', 'state-message', className)}
      data-state="error"
      ref={ref}
      role="alert"
      tabIndex={-1}
    >
      <h2 className="form-error-summary__title type-title-medium" id="form-error-summary-title">
        {title}
      </h2>
      <ul className="form-error-summary__list">
        {errors.map((error) => (
          <li key={error.id}>
            <a className="form-error-summary__link" href={`#${error.fieldId}`}>
              {error.message}
            </a>
          </li>
        ))}
      </ul>
    </div>
  );
}
