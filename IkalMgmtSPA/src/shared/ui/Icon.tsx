import type { ReactNode } from "react";

export function Icon({
  label,
  children,
  directional = false,
}: {
  readonly label?: string;
  readonly children: ReactNode;
  readonly directional?: boolean;
}) {
  const className = `icon${directional ? " icon--directional" : ""}`;
  return label === undefined ? (
    <span aria-hidden="true" className={className}>
      {children}
    </span>
  ) : (
    <span aria-label={label} className={className} role="img">
      {children}
    </span>
  );
}
