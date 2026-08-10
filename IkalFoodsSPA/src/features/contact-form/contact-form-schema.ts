import { z } from 'zod';

/**
 * R-004: Zod schema aligned to PublicContactMessageRequestWritable.
 * Only fields defined by the OpenAPI write schema.
 */

export const contactFormSchema = z
  .object({
    senderName: z.string().trim().min(1, { message: 'required' }).max(255),
    senderEmail: z
      .string()
      .trim()
      .max(255)
      .refine((value) => value.length === 0 || z.email().safeParse(value).success, {
        message: 'invalidEmail',
      }),
    senderPhone: z.string().trim().max(50),
    /** Local UI topic (R-003); maps to subject, not an OpenAPI enum field. */
    topic: z.string().trim(),
    subject: z.string().trim().max(255),
    messageBody: z.string().trim().min(1, { message: 'required' }).max(5000),
    /** Local consent gate — not a backend field; required before submit wiring. */
    privacyAcknowledged: z.boolean().refine((value) => value, {
      message: 'required',
    }),
    captchaToken: z.string().max(4096),
    /** Honeypot — must stay empty (OpenAPI `website`). */
    website: z.string().max(255),
  })
  .superRefine((value, context) => {
    const hasEmail = value.senderEmail.length > 0;
    const hasPhone = value.senderPhone.length > 0;
    if (!hasEmail && !hasPhone) {
      context.addIssue({
        code: 'custom',
        message: 'contactMethodRequired',
        path: ['senderEmail'],
      });
    }
  });

export type ContactFormValues = z.infer<typeof contactFormSchema>;

export const contactFormDefaults: ContactFormValues = {
  senderName: '',
  senderEmail: '',
  senderPhone: '',
  topic: '',
  subject: '',
  messageBody: '',
  privacyAcknowledged: false,
  captchaToken: '',
  website: '',
};
