/**
 * S-008: CV constraints from the local public write contract + backend defaults.
 *
 * Sources:
 * - PUBLIC_WRITE_AND_LEGAL_CONTRACTS.md (C-014)
 * - ApplicantCvUploadService CV MIME/extension allowlist
 * - spring.servlet.multipart.max-file-size default 10MB (application.yml)
 *
 * Not invented product rules — mirrors the local backend / controlled docs only.
 */

/** Matches backend multipart default `10MB` and FileSizeValidator. */
export const CV_MAX_SIZE_BYTES = 10 * 1024 * 1024;

export const CV_MAX_SIZE_MIB = 10;

/** Backend ApplicantCvUploadService.CV_CONTENT_TYPES */
export const CV_ALLOWED_MIME_TYPES = [
  'application/pdf',
  'application/msword',
  'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
] as const;

export type CvAllowedMimeType = (typeof CV_ALLOWED_MIME_TYPES)[number];

/** Backend requires PDF, DOC, or DOCX extension. */
export const CV_ALLOWED_EXTENSIONS = ['pdf', 'doc', 'docx'] as const;

export type CvAllowedExtension = (typeof CV_ALLOWED_EXTENSIONS)[number];

const MIME_BY_EXTENSION: Readonly<Record<CvAllowedExtension, CvAllowedMimeType>> = {
  pdf: 'application/pdf',
  doc: 'application/msword',
  docx: 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
};

/** HTML file input accept list from contract extensions + MIME types. */
export const CV_ACCEPT_ATTRIBUTE = [
  '.pdf',
  '.doc',
  '.docx',
  'application/pdf',
  'application/msword',
  'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
].join(',');

export type CvUploadConstraints = Readonly<{
  accept: string;
  allowedExtensions: readonly CvAllowedExtension[];
  allowedMimeTypes: readonly CvAllowedMimeType[];
  maxSizeBytes: number;
  maxSizeMib: number;
  /** Explicit: UI constraints are usability helpers, not security clearance. */
  claimsSecurityAcceptance: false;
  source: 'local-backend-public-cv-contract';
}>;

export const CV_UPLOAD_CONSTRAINTS: CvUploadConstraints = Object.freeze({
  accept: CV_ACCEPT_ATTRIBUTE,
  allowedExtensions: CV_ALLOWED_EXTENSIONS,
  allowedMimeTypes: CV_ALLOWED_MIME_TYPES,
  maxSizeBytes: CV_MAX_SIZE_BYTES,
  maxSizeMib: CV_MAX_SIZE_MIB,
  claimsSecurityAcceptance: false,
  source: 'local-backend-public-cv-contract',
});

export function extensionOfFilename(filename: string): string {
  const trimmed = filename.trim();
  const dot = trimmed.lastIndexOf('.');
  if (dot <= 0 || dot === trimmed.length - 1) return '';
  return trimmed.slice(dot + 1).toLowerCase();
}

export function isAllowedCvExtension(extension: string): extension is CvAllowedExtension {
  return (CV_ALLOWED_EXTENSIONS as readonly string[]).includes(extension.toLowerCase());
}

export function mimeForCvExtension(extension: string): CvAllowedMimeType | null {
  const normalized = extension.toLowerCase();
  if (!isAllowedCvExtension(normalized)) return null;
  return MIME_BY_EXTENSION[normalized];
}

/**
 * Resolve contentType for the grant request.
 * Prefer browser MIME when it matches the extension; otherwise map from extension.
 */
export function resolveCvContentType(file: File): string | null {
  const extension = extensionOfFilename(file.name);
  const fromExtension = mimeForCvExtension(extension);
  if (!fromExtension) return null;

  const browserType = file.type.trim().toLowerCase();
  if (!browserType) return fromExtension;
  if ((CV_ALLOWED_MIME_TYPES as readonly string[]).includes(browserType)) {
    // Extension and MIME must still agree (backend FileMimeTypePolicy).
    return browserType === fromExtension ? browserType : null;
  }
  return null;
}

export function formatCvConstraintsSummary(maxMib: number = CV_MAX_SIZE_MIB): string {
  return `PDF, DOC, DOCX · ≤ ${String(maxMib)} MB`;
}
