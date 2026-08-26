import { APPLICANT_PRIVACY_NOTICE_TYPE } from '@entities/legal-document/public-legal-model';
import { usePublicLegalDocument } from '@entities/legal-document/use-public-legal-document';
import { SafeHtml } from '@shared/ui/content/SafeHtml';
import { Link } from '@tanstack/react-router';
import { useTranslation } from 'react-i18next';

/**
 * Q-014 / S-018: applicant privacy from published APPLICANT_PRIVACY_NOTICE.
 * Displays title, version, and body from the local legal projection when available.
 * Does not invent notice copy.
 */
type ApplicantPrivacyAccessProps = {
  presentation?: 'card' | 'button';
};

export function ApplicantPrivacyAccess({ presentation = 'card' }: ApplicantPrivacyAccessProps) {
  const { t } = useTranslation();
  const noticeQuery = usePublicLegalDocument(APPLICANT_PRIVACY_NOTICE_TYPE, 'careers');
  const result = noticeQuery.data;

  const published =
    result?.ok === true
      ? {
          title: result.data.title?.trim(),
          version: result.data.version?.trim(),
          publishedAt: result.data.publishedAt,
          body: result.data.body?.trim(),
        }
      : null;

  const noticeState =
    noticeQuery.isLoading || noticeQuery.isPending
      ? 'loading'
      : published
        ? published.body
          ? 'published-with-body'
          : 'published'
        : 'unavailable';

  if (presentation === 'button') {
    return (
      <Link
        className="m3-button m3-button--elevated m3-state-layer"
        data-notice-state={noticeState}
        data-notice-type={APPLICANT_PRIVACY_NOTICE_TYPE}
        data-testid="applicant-privacy-link"
        to="/privacy"
      >
        {published?.title ?? t('routes.careers.privacyLink')}
      </Link>
    );
  }

  return (
    <aside
      className="applicant-privacy-access"
      data-notice-type={APPLICANT_PRIVACY_NOTICE_TYPE}
      data-testid="applicant-privacy-access"
      data-notice-state={noticeState}
    >
      <h2 className="type-title-small applicant-privacy-access__title">
        {published?.title ?? t('routes.careers.privacyLink')}
      </h2>
      {published?.version ? (
        <p className="type-label-medium applicant-privacy-access__meta">v{published.version}</p>
      ) : null}

      {noticeState === 'loading' ? (
        <p className="type-body-medium applicant-privacy-access__body" role="status">
          {t('network.loading')}
        </p>
      ) : null}

      {/* S-018: sanitize backend-published rich text; never invent applicant privacy copy. */}
      {published?.body ? (
        <div
          className="applicant-privacy-access__notice type-body-medium"
          data-testid="applicant-privacy-body"
        >
          <SafeHtml baseHeadingLevel={3} html={published.body} />
        </div>
      ) : noticeState === 'published' || noticeState === 'unavailable' ? (
        <p className="type-body-medium applicant-privacy-access__body">
          {t('routes.careers.privacyAccessDescription')}
        </p>
      ) : null}

      {/*
        Local SPA has no dedicated /legal/applicant-privacy route in the frozen MVP map.
        Published notice access is via the public legal document contract; navigation
        uses Privacy as the retained legal entry until a dedicated path is approved.
      */}
      <a
        className="m3-button m3-button--text m3-state-layer"
        data-testid="applicant-privacy-link"
        href="/privacy"
        rel="noopener noreferrer"
        target="_blank"
      >
        {published?.title ?? t('routes.careers.privacyLink')}
      </a>
    </aside>
  );
}
