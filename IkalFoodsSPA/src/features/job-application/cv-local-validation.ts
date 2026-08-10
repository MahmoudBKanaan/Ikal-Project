/**
 * S-009: Local usability validation for selected CV files.
 * Does not claim malware scan, signature, or security acceptance.
 */

import {
  CV_MAX_SIZE_BYTES,
  CV_UPLOAD_CONSTRAINTS,
  extensionOfFilename,
  isAllowedCvExtension,
  resolveCvContentType,
} from './cv-upload-constraints';

export type CvLocalValidationCode =
  | 'empty'
  | 'too-large'
  | 'type-not-allowed'
  | 'mime-extension-mismatch';

export type CvLocalValidationResult =
  | Readonly<{
      ok: true;
      /** Usability only — not a security verdict. */
      securityAccepted: false;
      originalFilename: string;
      contentType: string;
      sizeBytes: number;
    }>
  | Readonly<{
      ok: false;
      securityAccepted: false;
      code: CvLocalValidationCode;
      originalFilename: string;
      sizeBytes: number;
    }>;

/**
 * Client-side checks for UX before requesting a grant.
 * Backend remains authoritative for size, type, signature, and scan.
 */
export function validateCvFileLocally(file: File): CvLocalValidationResult {
  const originalFilename = file.name.trim();
  const sizeBytes = file.size;

  if (!originalFilename || sizeBytes <= 0) {
    return Object.freeze({
      ok: false,
      securityAccepted: false,
      code: 'empty',
      originalFilename,
      sizeBytes,
    });
  }

  if (sizeBytes > CV_MAX_SIZE_BYTES) {
    return Object.freeze({
      ok: false,
      securityAccepted: false,
      code: 'too-large',
      originalFilename,
      sizeBytes,
    });
  }

  const extension = extensionOfFilename(originalFilename);
  if (!isAllowedCvExtension(extension)) {
    return Object.freeze({
      ok: false,
      securityAccepted: false,
      code: 'type-not-allowed',
      originalFilename,
      sizeBytes,
    });
  }

  const contentType = resolveCvContentType(file);
  if (!contentType) {
    return Object.freeze({
      ok: false,
      securityAccepted: false,
      code: 'mime-extension-mismatch',
      originalFilename,
      sizeBytes,
    });
  }

  return Object.freeze({
    ok: true,
    securityAccepted: false,
    originalFilename,
    contentType,
    sizeBytes,
  });
}

/** Assert the module never marks local success as security acceptance. */
export function localValidationClaimsSecurity(): boolean {
  return CV_UPLOAD_CONSTRAINTS.claimsSecurityAcceptance;
}
