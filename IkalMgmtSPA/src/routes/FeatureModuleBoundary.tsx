import { Suspense, type ReactNode } from "react";
import { AppErrorBoundary } from "@shared/errors/AppErrorBoundary";

export function FeatureModuleBoundary({
  routeKey,
  children,
}: {
  readonly routeKey: string;
  readonly children: ReactNode;
}) {
  return (
    <AppErrorBoundary key={routeKey} scope="route">
      <Suspense
        fallback={
          <div
            aria-busy="true"
            aria-live="polite"
            className="app-shell"
            role="status"
          >
            <h1 className="visually-hidden">Loading page</h1>
            <p>Loading page…</p>
          </div>
        }
      >
        {children}
      </Suspense>
    </AppErrorBoundary>
  );
}
