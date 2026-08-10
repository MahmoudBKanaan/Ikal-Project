import { z } from 'zod';

/** Step 1 — personal details from OpenAPI write fields only (S-004). */
export const personalDetailsSchema = z.object({
  applicantName: z.string().trim().min(1, { message: 'required' }).max(255),
  applicantEmail: z
    .string()
    .trim()
    .min(1, { message: 'required' })
    .max(255)
    .refine((value) => z.email().safeParse(value).success, { message: 'invalidEmail' }),
  applicantPhone: z.string().trim().min(1, { message: 'required' }).max(50),
});

/** Step 2 — cover letter optional; CV filename local until upload contract completes. */
export const applicationDetailsSchema = z.object({
  coverLetter: z.string().trim().max(5000),
  cvFileName: z.string().trim().max(255),
});

/**
 * Step 3 — recruitment consent gate only (S-019).
 * Not a backend enum field. Not marketing opt-in. Must be explicitly checked.
 */
export const reviewConsentSchema = z.object({
  privacyAcknowledged: z.boolean().refine((value) => value, { message: 'required' }),
});

/** Default form values for step 3 — consent always starts unchecked. */
export const reviewConsentDefaults = Object.freeze({
  privacyAcknowledged: false as const,
});

export type PersonalDetailsValues = z.infer<typeof personalDetailsSchema>;
export type ApplicationDetailsValues = z.infer<typeof applicationDetailsSchema>;
export type ReviewConsentValues = z.infer<typeof reviewConsentSchema>;
