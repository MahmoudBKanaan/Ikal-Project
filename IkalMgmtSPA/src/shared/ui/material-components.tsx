import type { ReactNode } from "react";

export function AppBar({
  title,
  leading,
  actions,
}: {
  readonly title: string;
  readonly leading?: ReactNode;
  readonly actions?: ReactNode;
}) {
  return (
    <header className="app-bar">
      {leading}
      <strong className="app-bar__title">{title}</strong>
      {actions === undefined ? null : (
        <div aria-label="Page actions" className="app-bar__actions">
          {actions}
        </div>
      )}
    </header>
  );
}

export function NavigationList({
  label,
  children,
}: {
  readonly label: string;
  readonly children: ReactNode;
}) {
  return (
    <nav aria-label={label} className="navigation-list">
      {children}
    </nav>
  );
}

export function Card({
  heading,
  children,
}: {
  readonly heading?: string;
  readonly children: ReactNode;
}) {
  return (
    <article className="md-card">
      {heading === undefined ? null : <h2>{heading}</h2>}
      {children}
    </article>
  );
}

export function Chip({
  children,
  selected = false,
}: {
  readonly children: ReactNode;
  readonly selected?: boolean;
}) {
  return (
    <span className="md-chip" data-selected={selected}>
      {children}
    </span>
  );
}

export function AccessibleList({
  label,
  children,
}: {
  readonly label: string;
  readonly children: ReactNode;
}) {
  return (
    <ul aria-label={label} className="md-list">
      {children}
    </ul>
  );
}

export function Stepper({
  steps,
  current,
}: {
  readonly steps: readonly string[];
  readonly current: number;
}) {
  if (!Number.isSafeInteger(current) || current < 0 || current >= steps.length)
    throw new TypeError("Stepper current step is out of range");
  return (
    <ol aria-label="Progress steps" className="stepper">
      {steps.map((step, index) => (
        <li
          aria-current={index === current ? "step" : undefined}
          className={index < current ? "stepper__step--complete" : undefined}
          key={step}
        >
          <span aria-hidden="true">{String(index + 1)}</span>
          {step}
        </li>
      ))}
    </ol>
  );
}

export function Snackbar({
  message,
  action,
  important = false,
}: {
  readonly message: string;
  readonly action?: ReactNode;
  readonly important?: boolean;
}) {
  return (
    <div
      aria-live={important ? "assertive" : "polite"}
      className="snackbar"
      role={important ? "alert" : "status"}
    >
      <span>{message}</span>
      {action}
    </div>
  );
}

export function ProgressIndicator({
  label,
  value,
}: {
  readonly label: string;
  readonly value?: number;
}) {
  return (
    <div aria-live="polite" className="progress-indicator">
      <label>
        {label}
        <progress
          {...(value === undefined
            ? {}
            : { value: Math.max(0, Math.min(100, value)) })}
          max={100}
        />
      </label>
    </div>
  );
}
