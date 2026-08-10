import { SafeBackLink } from '@shared/ui/links/SafeBackLink';
import { FocusedTaskHeader } from '@shared/ui/shell/FocusedTaskHeader';
import { Outlet, useRouterState } from '@tanstack/react-router';
import { useTranslation } from 'react-i18next';

function safeJobId(pathname: string): string {
  const match = /^\/careers\/([^/]+)\/apply\/?$/u.exec(pathname);
  if (!match?.[1]) return '';
  try {
    return decodeURIComponent(match[1]);
  } catch {
    return '';
  }
}

export function FocusedApplicationShell() {
  const pathname = useRouterState({ select: (state) => state.location.pathname });
  const { t } = useTranslation();
  return (
    <div className="application-shell" data-shell="application">
      <FocusedTaskHeader
        backControl={
          <SafeBackLink
            className="focused-header__back"
            fallback="/careers/$jobId"
            jobId={safeJobId(pathname)}
            label={t('shell.backToJob')}
          />
        }
        title={t('routes.jobApplication.title')}
      />
      <main className="application-shell__route" id="main-content">
        <Outlet />
      </main>
    </div>
  );
}
