import { SkipLink } from '@shared/i18n/SkipLink';
import { RouterProvider } from '@tanstack/react-router';

import { ApplicationErrorBoundary } from './error-boundary/ApplicationErrorBoundary';
import { AppProviders } from './providers/AppProviders';
import { router } from './router';

export function App() {
  return (
    <ApplicationErrorBoundary>
      <AppProviders>
        <SkipLink />
        <RouterProvider router={router} />
      </AppProviders>
    </ApplicationErrorBoundary>
  );
}
