import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  parseUtcInstant,
  type UtcInstant,
} from "@shared/api/adapters/date-time";
import { collectionContent } from "@shared/api/adapters/collection";
import { isCanonicalPostgresUuid } from "@shared/api/adapters/postgres-uuid";

export const hiringPostPermission = Permission.RecruitmentJobManage;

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
const statuses = ["DRAFT", "PUBLISHED", "CLOSED", "ARCHIVED"] as const;
const actions = ["EDIT", "PREVIEW", "PUBLISH", "CLOSE", "ARCHIVE"] as const;
export const jobQuestionResponseTypes = [
  "SHORT_TEXT",
  "LONG_TEXT",
  "SINGLE_CHOICE",
  "MULTIPLE_CHOICE",
  "BOOLEAN",
] as const;

export type JobQuestionResponseType = (typeof jobQuestionResponseTypes)[number];

export interface JobQuestionInput {
  readonly promptEn: string;
  readonly promptAr: string;
  readonly responseType: JobQuestionResponseType;
  readonly required: boolean;
  readonly options: readonly string[];
}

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
  readonly archivedAt: UtcInstant | null;
  readonly brandId: string | null;
  readonly departmentId: string | null;
  readonly outletId: string | null;
  readonly applicationsOpenAt: UtcInstant;
  readonly applicationsCloseAt: UtcInstant;
  readonly version: number;
  readonly allowedActions: readonly (typeof actions)[number][];
}

export interface JobQuestionViewModel {
  readonly id: string;
  readonly jobPostId: string;
  readonly promptEn: string;
  readonly promptAr: string;
  readonly responseType: JobQuestionResponseType;
  readonly required: boolean;
  readonly options: readonly string[];
  readonly sortOrder: number;
  readonly version: number;
}

export interface HiringPostPreviewViewModel {
  readonly id: string;
  readonly title: string;
  readonly description: string;
  readonly requirements: string;
  readonly jobType: (typeof jobTypes)[number];
  readonly questions: readonly Readonly<{
    id: string;
    prompt: string;
    responseType: JobQuestionResponseType;
    required: boolean;
    options: readonly string[];
    sortOrder: number;
  }>[];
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
    archivedAt: nullableInstant(value["archivedAt"], "archivedAt"),
    brandId: nullableUuid(value["brandId"], "brandId"),
    departmentId: nullableUuid(value["departmentId"], "departmentId"),
    outletId: nullableUuid(value["outletId"], "outletId"),
    applicationsOpenAt: parseUtcInstant(
      value["applicationsOpenAt"] ??
        value["publishedAt"] ??
        "1970-01-01T00:00:00Z",
    ),
    applicationsCloseAt: parseUtcInstant(
      value["applicationsCloseAt"] ?? "9999-12-31T23:59:59Z",
    ),
    version:
      value["version"] === undefined ? 0 : integer(value["version"], "version"),
    allowedActions: (value["allowedActions"] === undefined
      ? []
      : array(value["allowedActions"], "allowedActions")
    ).map((action) => enumValue(action, actions, "allowedAction")),
  });
}

export function adaptHiringPostList(
  value: unknown,
): readonly HiringPostEditorViewModel[] {
  return Object.freeze(
    array(collectionContent(value), "job list").map(adaptHiringPost),
  );
}

export function adaptJobQuestions(
  value: unknown,
): readonly JobQuestionViewModel[] {
  return array(collectionContent(value), "questions")
    .map((item) => {
      if (!record(item)) throw new Error("Invalid question");
      return Object.freeze({
        id: uuid(item["id"], "id"),
        jobPostId: uuid(item["jobPostId"], "jobPostId"),
        promptEn: text(item["promptEn"], "promptEn"),
        promptAr: text(item["promptAr"], "promptAr"),
        responseType: enumValue(
          item["responseType"],
          jobQuestionResponseTypes,
          "responseType",
        ),
        required: item["required"] === true,
        options: array(item["options"], "options").map((option) =>
          text(option, "option"),
        ),
        sortOrder: integer(item["sortOrder"], "sortOrder"),
        version: integer(item["version"], "version"),
      });
    })
    .sort((left, right) => left.sortOrder - right.sortOrder);
}

export function adaptHiringPostPreview(
  value: unknown,
): HiringPostPreviewViewModel {
  if (!record(value)) throw new Error("Invalid job preview");
  return Object.freeze({
    id: uuid(value["id"], "id"),
    title: text(value["title"], "title"),
    description: text(value["description"], "description"),
    requirements: text(value["requirements"], "requirements"),
    jobType: enumValue(value["jobType"], jobTypes, "jobType"),
    questions: array(value["questions"], "questions").map((item) => {
      if (!record(item)) throw new Error("Invalid preview question");
      return Object.freeze({
        id: uuid(item["id"], "id"),
        prompt: text(item["prompt"], "prompt"),
        responseType: enumValue(
          item["responseType"],
          jobQuestionResponseTypes,
          "responseType",
        ),
        required: item["required"] === true,
        options: array(item["options"], "options").map((option) =>
          text(option, "option"),
        ),
        sortOrder: integer(item["sortOrder"], "sortOrder"),
      });
    }),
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
  location: true,
  privacyNoticeLink: false,
  applicantCount: false,
  publishAction: true,
  closeAction: true,
  optimisticVersion: true,
  questionUpdate: true,
  questionReorder: true,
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
  if (!isCanonicalPostgresUuid(result)) throw new Error(`Invalid ${field}`);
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

function nullableUuid(value: unknown, field: string): string | null {
  return value == null ? null : uuid(value, field);
}

function integer(value: unknown, field: string): number {
  if (typeof value !== "number" || !Number.isSafeInteger(value) || value < 0)
    throw new Error(`Invalid ${field}`);
  return value;
}

function array(value: unknown, field: string): readonly unknown[] {
  if (!Array.isArray(value)) throw new Error(`Invalid ${field}`);
  return value;
}
