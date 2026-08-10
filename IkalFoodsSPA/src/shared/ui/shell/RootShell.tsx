import { QueryLifecycleManager } from '@shared/api/QueryLifecycleManager';
import { Outlet, useRouterState } from '@tanstack/react-router';

import { FocusedApplicationShell } from './FocusedApplicationShell';
import { PublicBrowsingShell } from './PublicBrowsingShell';

const applicationPathPattern = /^\/careers\/[^/]+\/apply\/?$/u;

export function RootShell() {
  const pathname = useRouterState({ select: (state) => state.location.pathname });
  // Must render under RouterProvider so cancel-on-navigate has router state (L-016).
  return (
    <>
      <QueryLifecycleManager />
      {import.meta.env.DEV && pathname === '/__design-system' ? (
        <Outlet />
      ) : applicationPathPattern.test(pathname) ? (
        <FocusedApplicationShell />
      ) : (
        <PublicBrowsingShell />
      )}
    </>
  );
}
