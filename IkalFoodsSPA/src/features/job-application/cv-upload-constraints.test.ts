import {
  CV_ACCEPT_ATTRIBUTE,
  CV_MAX_SIZE_BYTES,
  CV_UPLOAD_CONSTRAINTS,
  extensionOfFilename,
  formatCvConstraintsSummary,
  resolveCvContentType,
} from './cv-upload-constraints';

describe('cv-upload-constraints (S-008)', () => {
  it('exposes backend-aligned types, size, and accept list', () => {
    expect(CV_UPLOAD_CONSTRAINTS.maxSizeBytes).toBe(10 * 1024 * 1024);
    expect(CV_UPLOAD_CONSTRAINTS.maxSizeBytes).toBe(CV_MAX_SIZE_BYTES);
    expect(CV_UPLOAD_CONSTRAINTS.allowedExtensions).toEqual(['pdf', 'doc', 'docx']);
    expect(CV_UPLOAD_CONSTRAINTS.allowedMimeTypes).toContain('application/pdf');
    expect(CV_UPLOAD_CONSTRAINTS.claimsSecurityAcceptance).toBe(false);
    expect(CV_ACCEPT_ATTRIBUTE).toContain('.pdf');
    expect(formatCvConstraintsSummary()).toMatch(/10/);
  });

  it('maps browser file metadata to grant contentType when consistent', () => {
    const pdf = new File(['%PDF'], 'resume.pdf', { type: 'application/pdf' });
    expect(resolveCvContentType(pdf)).toBe('application/pdf');
    expect(extensionOfFilename('resume.PDF')).toBe('pdf');
  });

  it('rejects MIME that does not match extension', () => {
    const mismatch = new File(['x'], 'resume.pdf', { type: 'application/msword' });
    expect(resolveCvContentType(mismatch)).toBeNull();
  });
});
