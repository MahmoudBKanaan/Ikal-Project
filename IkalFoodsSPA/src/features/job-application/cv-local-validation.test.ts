import { localValidationClaimsSecurity, validateCvFileLocally } from './cv-local-validation';
import { CV_MAX_SIZE_BYTES } from './cv-upload-constraints';

describe('cv-local-validation (S-009)', () => {
  it('never claims security acceptance', () => {
    expect(localValidationClaimsSecurity()).toBe(false);
    const ok = validateCvFileLocally(
      new File(['content'], 'cv.pdf', { type: 'application/pdf' }),
    );
    expect(ok.ok).toBe(true);
    if (ok.ok) expect(ok.securityAccepted).toBe(false);
  });

  it('rejects empty, oversized, and disallowed types for usability', () => {
    expect(validateCvFileLocally(new File([], 'empty.pdf', { type: 'application/pdf' })).ok).toBe(
      false,
    );
    const huge = {
      name: 'big.pdf',
      size: CV_MAX_SIZE_BYTES + 1,
      type: 'application/pdf',
    } as File;
    const hugeResult = validateCvFileLocally(huge);
    expect(hugeResult.ok).toBe(false);
    if (!hugeResult.ok) expect(hugeResult.code).toBe('too-large');

    const exe = validateCvFileLocally(
      new File(['x'], 'photo.png', { type: 'image/png' }),
    );
    expect(exe.ok).toBe(false);
    if (!exe.ok) expect(exe.code).toBe('type-not-allowed');
  });
});
