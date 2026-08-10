import {
  applicationDetailsSchema,
  personalDetailsSchema,
  reviewConsentDefaults,
  reviewConsentSchema,
} from './application-form-schema';

describe('application form schema (S-019, S-021 validation)', () => {
  it('requires personal fields and valid email', () => {
    expect(personalDetailsSchema.safeParse({}).success).toBe(false);
    expect(
      personalDetailsSchema.safeParse({
        applicantName: 'Sara',
        applicantEmail: 'not-an-email',
        applicantPhone: '+9665',
      }).success,
    ).toBe(false);
    expect(
      personalDetailsSchema.safeParse({
        applicantName: 'Sara',
        applicantEmail: 'sara@example.test',
        applicantPhone: '+966501234567',
      }).success,
    ).toBe(true);
  });

  it('S-019: recruitment consent defaults unchecked and is required', () => {
    expect(reviewConsentDefaults.privacyAcknowledged).toBe(false);
    expect(reviewConsentSchema.safeParse({ privacyAcknowledged: false }).success).toBe(false);
    expect(reviewConsentSchema.safeParse({ privacyAcknowledged: true }).success).toBe(true);
  });

  it('allows optional cover letter and empty CV name', () => {
    expect(
      applicationDetailsSchema.safeParse({ coverLetter: '', cvFileName: '' }).success,
    ).toBe(true);
  });
});
