/**
 * Shared legal document route (T-001–T-005).
 * Loads GET /api/v1/public/legal-documents/{type} via usePublicLegalDocument.
 */

import { buildLegalDocumentProjection } from '@entities/legal-document/legal-document-projection';
import { isPublishedLegalDocument } from '@entities/legal-document/public-legal-model';
import { usePublicLegalDocument } from '@entities/legal-document/use-public-legal-document';
import { isServedFromCache } from '@shared/api/cached-query-result';
import { isGenericUnavailableFailure } from '@shared/api/error-mapping';
import { runtimeConfig } from '@shared/config/runtime-config';
import { useRouteDocumentMeta } from '@shared/seo/use-route-document-meta';
import { StatePanel } from '@shared/ui/content/StatePanel';
import { LegalDocumentReader, type LegalTocItem } from '@shared/ui/legal/LegalDocumentReader';
import { PageContainer } from '@shared/ui/shell/PageContainer';
import { Skeleton } from '@shared/ui/Skeleton/Skeleton';
import { Link, useRouterState } from '@tanstack/react-router';
import { useCallback, useMemo, useState } from 'react';
import { useTranslation } from 'react-i18next';

import type { PublicLegalDocumentType } from '@entities/legal-document/public-legal-model';
import type { PublicQueryRoute } from '@shared/api/query-keys';
import type { TextSizeLevel } from '@shared/ui/legal/TextSizeControls';

export type LegalDocumentRouteProps = Readonly<{
  legalType: PublicLegalDocumentType;
  routeKey: 'privacy' | 'terms' | 'cookies';
  queryRoute: PublicQueryRoute;
}>;

function plainTextFromHtml(html: string): string {
  return html
    .replace(/<\/(p|h[2-4]|li|div)>/giu, '\n')
    .replace(/<br\s*\/?>/giu, '\n')
    .replace(/<[^>]+>/gu, '')
    .replace(/\n{3,}/gu, '\n\n')
    .trim();
}

/**
 * Renders a published legal document for Privacy / Terms / Cookies.
 */
export function LegalDocumentRoute({ legalType, queryRoute, routeKey }: LegalDocumentRouteProps) {
  const { t, i18n } = useTranslation();
  const hash = useRouterState({ select: (state) => state.location.hash });
  const [textSize, setTextSize] = useState<TextSizeLevel>(1);

  const legalQuery = usePublicLegalDocument(legalType, queryRoute);
  const result = legalQuery.data;
  const loading = legalQuery.isLoading || legalQuery.isPending;
  const fromCache = isServedFromCache(result);

  const missing =
    !loading && result && !result.ok && isGenericUnavailableFailure(result.failureKind);
  const transportError =
    !loading && result && !result.ok && !isGenericUnavailableFailure(result.failureKind);
  const ok = result?.ok === true;
  const published = ok && isPublishedLegalDocument(result.data) ? result.data : null;

  const projection = useMemo(() => {
    if (!published) return null;
    return buildLegalDocumentProjection(published, {
      cookieConsentEnabled: runtimeConfig.cookieConsentEnabled,
    });
  }, [published]);

  const documentTitle = useMemo(() => {
    const pageTitle = missing
      ? t('routes.unavailable.title')
      : (projection?.title ?? t(`routes.${routeKey}.title`));
    return `${pageTitle} · ${t('foundation.title')}`;
  }, [missing, projection?.title, routeKey, t]);

  useRouteDocumentMeta({
    title: documentTitle,
    description: projection?.title ?? t(`routes.${routeKey}.title`),
    // T-016: noindex only when load finished and document is missing/unusable
    noIndex: !loading && (Boolean(missing) || projection === null),
  });

  const onDownload = useCallback(() => {
    if (!projection) return;
    // T-005: download plain text where supported — never invent PDF/binary.
    const lines = [
      projection.title,
      projection.version ? `Version: ${projection.version}` : '',
      projection.publishedAt ? `Published: ${projection.publishedAt}` : '',
      '',
      plainTextFromHtml(projection.body),
    ].filter((line, index, arr) => line !== '' || (index > 0 && arr[index - 1] !== ''));
    const blob = new Blob([lines.join('\n')], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const anchor = window.document.createElement('a');
    anchor.href = url;
    anchor.download = `${routeKey}-${projection.version ?? 'current'}.txt`;
    anchor.rel = 'noopener';
    anchor.click();
    URL.revokeObjectURL(url);
  }, [projection, routeKey]);

  const onPrint = useCallback(() => {
    window.print();
  }, []);

  const toc: readonly LegalTocItem[] = projection?.toc ?? [];

  return (
    <PageContainer
      className="legal-route"
      data-legal-type={legalType}
      data-locale={i18n.language}
      data-route={routeKey}
      lang={i18n.language}
    >
      {loading ? (
        <section aria-busy="true" aria-label={t('network.loading')} data-testid="legal-loading">
          <Skeleton height="4rem" variant="rectangular" />
          <Skeleton height="12rem" variant="rectangular" />
        </section>
      ) : null}

      {/* T-005: offline current-version / stale cache indicator */}
      {fromCache && projection ? (
        <p className="legal-route__stale type-label-large" data-state="stale" role="status">
          {t('routes.legal.offlineCurrentVersion')}
        </p>
      ) : null}

      {missing || (ok && !projection) ? (
        <StatePanel
          description={t('routes.legal.unavailableDescription')}
          title={t('routes.legal.unavailableTitle')}
          variant="unavailable"
        >
          <Link className="m3-button m3-button--tonal m3-state-layer" to="/contact">
            {t('routes.legal.contactLink')}
          </Link>
        </StatePanel>
      ) : null}

      {transportError ? (
        <StatePanel
          description={t('network.error')}
          onRetry={() => {
            void legalQuery.refetch();
          }}
          title={t('network.unavailable')}
          variant={result.failureKind === 'network-offline' ? 'offline' : 'error'}
        />
      ) : null}

      {projection && published ? (
        <LegalDocumentReader
          bodyHtml={projection.body}
          decreaseLabel={t('routes.legal.textSmaller')}
          deepLinkHash={hash}
          document={published}
          downloadControl={
            <button
              className="m3-button m3-button--text m3-state-layer"
              data-testid="legal-download"
              onClick={onDownload}
              type="button"
            >
              {t('routes.legal.download')}
            </button>
          }
          increaseLabel={t('routes.legal.textLarger')}
          onTextSizeChange={setTextSize}
          printControl={
            <button
              className="m3-button m3-button--text m3-state-layer"
              data-testid="legal-print"
              onClick={onPrint}
              type="button"
            >
              {t('routes.legal.print')}
            </button>
          }
          publishedLabel={t('routes.legal.publishedLabel')}
          relatedLinks={
            <div className="legal-route__related" data-testid="legal-related">
              <p className="type-title-small">{t('routes.legal.relatedTitle')}</p>
              <ul className="legal-route__related-list">
                {projection.related.map((link) => (
                  <li key={link.to}>
                    <Link className="m3-button m3-button--text m3-state-layer" to={link.to}>
                      {t(`routes.${link.labelKey}.title`)}
                    </Link>
                  </li>
                ))}
              </ul>
            </div>
          }
          resetLabel={t('routes.legal.textReset')}
          showToolbar={false}
          textSizeLevel={textSize}
          toc={toc}
          tocLabel={t('routes.legal.tocLabel')}
          versionLabel={t('routes.legal.versionLabel')}
        />
      ) : null}
    </PageContainer>
  );
}
