import type { PublicLegalDocumentResponse } from '@shared/api/generated/types.gen';

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function asString(value: unknown): string | undefined {
  return typeof value === 'string' && value.trim().length > 0 ? value.trim() : undefined;
}

const LEGAL_TYPES = new Set<string>([
  'PRIVACY_POLICY',
  'TERMS_AND_CONDITIONS',
  'COOKIE_POLICY',
  'APPLICANT_PRIVACY_NOTICE',
  'CUSTOMER_PRIVACY_NOTICE',
  'EMPLOYEE_PRIVACY_NOTICE',
  'REFUND_POLICY',
  'DELIVERY_POLICY',
]);

export function parsePublicLegalDocument(data: unknown): PublicLegalDocumentResponse {
  if (!isRecord(data)) {
    throw new Error('Public legal document projection must be an object.');
  }

  const typeRaw = asString(data.type);
  const type =
    typeRaw && LEGAL_TYPES.has(typeRaw)
      ? (typeRaw as PublicLegalDocumentResponse['type'])
      : undefined;

  return {
    type,
    version: asString(data.version),
    title: asString(data.title),
    body: asString(data.body),
    publishedAt: asString(data.publishedAt),
  };
}

export const APPLICANT_PRIVACY_NOTICE_TYPE = 'APPLICANT_PRIVACY_NOTICE' as const;

/** T-001: Privacy route → frozen public legal type. */
export const PRIVACY_POLICY_TYPE = 'PRIVACY_POLICY' as const;

/** T-002: Terms route → frozen public legal type. */
export const TERMS_AND_CONDITIONS_TYPE = 'TERMS_AND_CONDITIONS' as const;

/** Conditional cookies route type when consent mode is enabled. */
export const COOKIE_POLICY_TYPE = 'COOKIE_POLICY' as const;

export type PublicLegalDocumentType = NonNullable<PublicLegalDocumentResponse['type']>;

export function isPublishedLegalDocument(
  data: PublicLegalDocumentResponse | null | undefined,
): data is PublicLegalDocumentResponse & {
  title: string;
  body: string;
} {
  return Boolean(data?.title?.trim() && data.body?.trim());
}
