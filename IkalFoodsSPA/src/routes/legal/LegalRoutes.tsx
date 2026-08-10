import {
  COOKIE_POLICY_TYPE,
  PRIVACY_POLICY_TYPE,
  TERMS_AND_CONDITIONS_TYPE,
} from '@entities/legal-document/public-legal-model';

import { LegalDocumentRoute } from './LegalDocumentRoute';

/** T-001: Privacy → GET /api/v1/public/legal-documents/PRIVACY_POLICY */
export function PrivacyRoute() {
  return (
    <LegalDocumentRoute
      legalType={PRIVACY_POLICY_TYPE}
      queryRoute="privacy"
      routeKey="privacy"
    />
  );
}

/** T-002: Terms → GET /api/v1/public/legal-documents/TERMS_AND_CONDITIONS */
export function TermsRoute() {
  return (
    <LegalDocumentRoute
      legalType={TERMS_AND_CONDITIONS_TYPE}
      queryRoute="terms"
      routeKey="terms"
    />
  );
}

/** Conditional cookies policy when consent mode is enabled. */
export function CookiesRoute() {
  return (
    <LegalDocumentRoute
      legalType={COOKIE_POLICY_TYPE}
      queryRoute="cookies"
      routeKey="cookies"
    />
  );
}
