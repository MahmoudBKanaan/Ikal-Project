import type { HiringJobType } from "./validation";

const JOB_TYPE_LABELS: Readonly<
  Record<HiringJobType, Readonly<{ ar: string; en: string }>>
> = {
  FULL_TIME: { ar: "دوام كامل", en: "Full-time" },
  PART_TIME: { ar: "دوام جزئي", en: "Part-time" },
  CONTRACT: { ar: "عقد", en: "Contract" },
  INTERNSHIP: { ar: "تدريب", en: "Internship" },
  TEMPORARY: { ar: "مؤقت", en: "Temporary" },
};

/** The saved value is always the canonical backend enum; only its label changes by locale. */
export function hiringJobTypeLabel(
  jobType: HiringJobType,
  locale: "ar" | "en",
): string {
  return JOB_TYPE_LABELS[jobType][locale];
}
