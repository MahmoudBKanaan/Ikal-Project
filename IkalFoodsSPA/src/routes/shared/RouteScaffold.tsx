import { useTranslation } from 'react-i18next';

import type { ReactNode } from 'react';

export type RouteCopyKey =
  | 'home'
  | 'about'
  | 'brands'
  | 'brandDetail'
  | 'services'
  | 'contact'
  | 'careers'
  | 'jobDetail'
  | 'jobApplication'
  | 'privacy'
  | 'terms'
  | 'cookies'
  | 'faq';

type RouteScaffoldProps = {
  backLink?: ReactNode;
  route: RouteCopyKey;
};

export function RouteScaffold({ backLink, route }: RouteScaffoldProps) {
  const { t } = useTranslation();
  return (
    <main className="route-page" id="main-content">
      {backLink ? <div className="route-page__back">{backLink}</div> : null}
      <div className="route-page__surface m3-surface" data-surface="card">
        <p className="type-label-large route-page__eyebrow">{t('routeFoundation.status')}</p>
        <h1 className="type-headline-large">{t(`routes.${route}.title`)}</h1>
        <p className="type-body-large">{t('routeFoundation.description')}</p>
      </div>
    </main>
  );
}
