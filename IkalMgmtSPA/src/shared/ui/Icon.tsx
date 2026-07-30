import type { ReactNode } from "react";

export function Icon({
  label,
  children,
}: {
  readonly label?: string;
  readonly children: ReactNode;
}) {
  return label === undefined ? (
    <span aria-hidden="true" className="icon">
      {children}
    </span>
  ) : (
    <span aria-label={label} className="icon" role="img">
      {children}
    </span>
  );
}
