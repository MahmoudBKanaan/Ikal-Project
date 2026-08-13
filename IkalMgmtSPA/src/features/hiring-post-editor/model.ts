import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import {
  parseUtcInstant,
  type UtcInstant,
} from "@shared/api/adapters/date-time";

export const hiringPostPermission = "recruitment.manage";

export function hiringPostAccess(permissions: ReadonlySet<string>) {
  return Object.freeze({
    mayLoad: permissions.has(hiringPostPermission),
    maySave: permissions.has(hiringPostPermission),
  });
}

const jobTypes = [
  "FULL_TIME",
  "PART_TIME",
  "CONTRACT",
  "INTERNSHIP",
  "TEMPORARY",
] as const;
const statuses = ["DRAFT", "PUBLISHED", "CLOSED"] as const;

export interface HiringPostEditorViewModel {
  readonly id: string;
  readonly companyId: string;
  readonly title: Readonly<{ en: string; ar: string }>;
  readonly description: Readonly<{ en: string; ar: string }>;
  readonly requirements: Readonly<{ en: string; ar: string }>;
  readonly jobType: (typeof jobTypes)[number];
  readonly status: (typeof statuses)[number];
  readonly publishedAt: UtcInstant | null;
  readonly closedAt: UtcInstant | null;
}

export function adaptHiringPost(value: unknown): HiringPostEditorViewModel {
  if (!record(value)) throw new Error("Invalid hiring post");
  return Object.freeze({
    id: uuid(value["id"], "id"),
    companyId: uuid(value["ikalCompanyId"], "ikalCompanyId"),
    title: bilingual(value, "title"),
    description: bilingual(value, "description"),
    requirements: bilingual(value, "requirements"),
    jobType: enumValue(value["jobType"], jobTypes, "jobType"),
    status: enumValue(value["status"], statuses, "status"),
    publishedAt: nullableInstant(value["publishedAt"], "publishedAt"),
    closedAt: nullableInstant(value["closedAt"], "closedAt"),
  });
}

export function hiringPostQueryKey(scope: CurrentScope, jobId: string) {
  return [
    "recruitment",
    "hiring-post-editor",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
    jobId,
  ] as const;
}

export const hiringPostContract = Object.freeze({
  listProjectionUsedForEdit: false,
  dedicatedDetail: true,
  bilingualContent: true,
  jobType: true,
  serverOwnedStatus: true,
  serverOwnedLifecycleInstants: true,
  location: false,
  privacyNoticeLink: false,
  applicantCount: false,
  publishAction: false,
  closeAction: false,
  optimisticVersion: false,
});

export const hiringPostPrivacyPolicy = Object.freeze({
  persistentCacheAllowed: false,
  payloadsAllowedInUrlsLogsOrAnalytics: false,
  screenshotsMayContainRealApplicantOrJobData: false,
  realDataInFixtures: false,
  clearOnLogoutOrScopeChange: true,
});

export const hiringPostDisplayPolicy = Object.freeze({
  directionSource: "locale-and-backend-meta",
  bidiIsolation: true,
  timeZone: "Asia/Riyadh",
  instantSource: "backend-only",
  currency: "not-applicable-no-money-field",
});

export type HiringPostEditorState =
  | { readonly kind: "loading" }
  | { readonly kind: "empty" }
  | { readonly kind: "filtered-empty" }
  | { readonly kind: "permission-limited" }
  | { readonly kind: "validation" }
  | { readonly kind: "conflict" }
  | { readonly kind: "rate-limited" }
  | { readonly kind: "integration-error" }
  | { readonly kind: "offline" }
  | { readonly kind: "disabled" }
  | { readonly kind: "submitting" }
  | { readonly kind: "not-found" }
  | {
      readonly kind: "success";
      readonly job: HiringPostEditorViewModel;
      readonly canSave: boolean;
    };

function record(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

function text(value: unknown, field: string): string {
  if (typeof value !== "string" || value.trim() === "")
    throw new Error(`Invalid ${field}`);
  return value;
}

function bilingual(value: Record<string, unknown>, prefix: string) {
  return Object.freeze({
    en: text(value[`${prefix}En`], `${prefix}En`),
    ar: text(value[`${prefix}Ar`], `${prefix}Ar`),
  });
}

function uuid(value: unknown, field: string): string {
  const result = text(value, field);
  if (
    !/^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/iu.test(
      result,
    )
  )
    throw new Error(`Invalid ${field}`);
  return result;
}

function enumValue<T extends string>(
  value: unknown,
  allowed: readonly T[],
  field: string,
): T {
  if (typeof value !== "string" || !allowed.includes(value as T))
    throw new Error(`Invalid ${field}`);
  return value as T;
}

function nullableInstant(value: unknown, field: string): UtcInstant | null {
  if (value == null) return null;
  try {
    return parseUtcInstant(value);
  } catch {
    throw new Error(`Invalid ${field}`);
  }
}
