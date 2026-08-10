import { usePublicLegalDocument } from '@entities/legal-document/use-public-legal-document';
import { Link } from '@tanstack/react-router';
import { useTranslation } from 'react-i18next';

/**
 * R-006: contact-form privacy notice from a published legal projection.
 * Prefers CUSTOMER_PRIVACY_NOTICE when published; does not invent notice body.
 * Never substitutes fabricated contact-only text (CONTRACT-NOTE M-012).
 */
export function ContactPrivacyNotice() {
  const { t } = useTranslation();
  const customerNotice = usePublicLegalDocument('CUSTOMER_PRIVACY_NOTICE', 'contact');
  const privacyPolicy = usePublicLegalDocument('PRIVACY_POLICY', 'contact');

  const customer = customerNotice.data;
  const policy = privacyPolicy.data;

  const publishedCustomer =
    customer?.ok === true
      ? {
          title: customer.data.title?.trim(),
          version: customer.data.version?.trim(),
        }
      : null;

  const publishedPolicy =
    policy?.ok === true
      ? {
          title: policy.data.title?.trim(),
          version: policy.data.version?.trim(),
        }
      : null;

  // Prefer contact-oriented customer notice when seeded; otherwise policy metadata only.
  const published = publishedCustomer ?? publishedPolicy;
  const noticeState =
    customerNotice.isLoading ||
    customerNotice.isPending ||
    privacyPolicy.isLoading ||
    privacyPolicy.isPending
      ? 'loading'
      : publishedCustomer
        ? 'customer-notice'
        : publishedPolicy
          ? 'privacy-policy'
          : 'unavailable';

  return (
    <aside
      className="contact-privacy-notice"
      data-notice-state={noticeState}
      data-testid="contact-privacy-notice"
    >
      <h2 className="type-title-small">{published?.title ?? t('routes.contact.privacyTitle')}</h2>
      {published?.version ? (
        <p className="type-label-medium contact-privacy-notice__meta">v{published.version}</p>
      ) : null}
      <p className="type-body-medium">{t('routes.contact.privacyDescription')}</p>
      <Link className="m3-button m3-button--text m3-state-layer" to="/privacy">
        {published?.title ?? t('routes.privacy.title')}
      </Link>
    </aside>
  );
}
