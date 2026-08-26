export type HiringJobType =
  "FULL_TIME" | "PART_TIME" | "CONTRACT" | "INTERNSHIP" | "TEMPORARY";

export interface HiringPostInput {
  readonly titleEn: string;
  readonly titleAr: string;
  readonly descriptionEn: string;
  readonly descriptionAr: string;
  readonly requirementsEn: string;
  readonly requirementsAr: string;
  readonly jobType: HiringJobType;
  readonly brandId?: string | null;
  readonly departmentId?: string | null;
  readonly outletId?: string | null;
  readonly applicationsOpenAt?: string;
  readonly applicationsCloseAt?: string;
  readonly version?: number;
}

export type HiringPostField = keyof HiringPostInput;

export function validateHiringPostInput(
  input: HiringPostInput,
): Readonly<Partial<Record<HiringPostField, string>>> {
  const errors: Partial<Record<HiringPostField, string>> = {};
  for (const field of ["titleEn", "titleAr"] as const)
    validateText(input[field], field, 255, errors);
  for (const field of [
    "descriptionEn",
    "descriptionAr",
    "requirementsEn",
    "requirementsAr",
  ] as const)
    validateText(input[field], field, 10_000, errors);
  if (
    !["FULL_TIME", "PART_TIME", "CONTRACT", "INTERNSHIP", "TEMPORARY"].includes(
      input.jobType,
    )
  )
    errors.jobType = "invalid-enum";
  if (
    input.version !== undefined &&
    (!Number.isSafeInteger(input.version) || input.version < 0)
  )
    errors.version = "invalid-version";
  if (
    input.applicationsOpenAt !== undefined ||
    input.applicationsCloseAt !== undefined
  ) {
    const openAt = Date.parse(input.applicationsOpenAt ?? "");
    const closeAt = Date.parse(input.applicationsCloseAt ?? "");
    if (!Number.isFinite(openAt)) errors.applicationsOpenAt = "invalid-date";
    if (!Number.isFinite(closeAt) || closeAt <= openAt)
      errors.applicationsCloseAt = "invalid-date-range";
  }
  return Object.freeze(errors);
}

function validateText(
  value: string,
  field: HiringPostField,
  maximumCodePoints: number,
  errors: Partial<Record<HiringPostField, string>>,
) {
  if (value.trim() === "") errors[field] = "required";
  else if (containsProhibitedControl(value))
    errors[field] = "control-character";
  else if (codePointLength(value) > maximumCodePoints)
    errors[field] = "too-long";
}

function containsProhibitedControl(value: string): boolean {
  for (const character of value) {
    const code = character.codePointAt(0) ?? 0;
    if (
      code === 127 ||
      code <= 8 ||
      code === 11 ||
      code === 12 ||
      (code >= 14 && code <= 31)
    )
      return true;
  }
  return false;
}

function codePointLength(value: string): number {
  let length = 0;
  for (let index = 0; index < value.length; length += 1) {
    index += (value.codePointAt(index) ?? 0) > 0xffff ? 2 : 1;
  }
  return length;
}
