import type { PublicJobResponse } from '@shared/api/generated/types.gen';

export type PublicJobType = NonNullable<PublicJobResponse['jobType']>;

const JOB_TYPE_LABELS: Readonly<Record<PublicJobType, Readonly<{ ar: string; en: string }>>> = {
  FULL_TIME: { ar: 'دوام كامل', en: 'Full-time' },
  PART_TIME: { ar: 'دوام جزئي', en: 'Part-time' },
  CONTRACT: { ar: 'عقد', en: 'Contract' },
  INTERNSHIP: { ar: 'تدريب', en: 'Internship' },
  TEMPORARY: { ar: 'مؤقت', en: 'Temporary' },
};

/**
 * Resolves the backend's language-neutral job-type enum to public bilingual copy.
 * The stable enum remains the stored/filter value; only its presentation is localized.
 */
export function jobTypeLabel(
  jobType: PublicJobType | undefined,
  locale: string,
): string | undefined {
  if (!jobType) return undefined;
  return JOB_TYPE_LABELS[jobType][locale.toLowerCase().startsWith('ar') ? 'ar' : 'en'];
}
