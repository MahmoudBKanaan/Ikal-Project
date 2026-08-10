import { useRouteDocumentMeta } from '@shared/seo/use-route-document-meta';
import { Link } from '@tanstack/react-router';
import { useMemo } from 'react';
import { useTranslation } from 'react-i18next';

/**
 * T-015 / T-016: wildcard Not Found and generic unavailable surface.
 * Generic bilingual copy only — never reveals why a route is missing.
 * Marks robots noindex for missing paths.
 */
export function GenericUnavailable() {
  const { t } = useTranslation();

  const title = useMemo(
    () => `${t('routes.unavailable.title')} · ${t('foundation.title')}`,
    [t],
  );

  useRouteDocumentMeta({
    title,
    description: t('routes.unavailable.description'),
    noIndex: true,
  });

  return (
    <main
      className="safe-error state-message page-container"
      data-route="not-found"
      data-state="information"
      data-testid="generic-unavailable"
      data-unavailable="generic"
      id="main-content"
    >
      <div className="m3-surface-tone m3-surface-tone--container-low generic-unavailable__panel">
        <h1 className="type-headline-large">{t('routes.unavailable.title')}</h1>
        <p className="type-body-large">{t('routes.unavailable.description')}</p>
        <Link className="m3-button m3-button--tonal m3-state-layer" to="/">
          {t('routes.unavailable.action')}
        </Link>
      </div>
    </main>
  );
}
