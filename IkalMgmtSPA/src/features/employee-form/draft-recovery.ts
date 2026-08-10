import {
  compareConflictVersions,
  reapplyConflictChanges,
  type ConflictDifference,
} from "@shared/forms/conflict";
import { shouldAllowNavigation } from "@shared/forms/unsaved-changes";

export const employeeFormComparableFields = Object.freeze([
  "legalEntityId",
  "brandId",
  "fullNameEn",
  "fullNameAr",
  "phone",
  "email",
  "hireDate",
]);

export function allowEmployeeFormNavigation(
  isDirty: boolean,
  confirmDiscard: () => boolean,
): boolean {
  return shouldAllowNavigation(isDirty, confirmDiscard);
}

export function compareEmployeeFormConflict(
  attempted: Readonly<Record<string, unknown>>,
  latest: Readonly<Record<string, unknown>>,
): readonly ConflictDifference[] {
  return compareConflictVersions(
    attempted,
    latest,
    employeeFormComparableFields,
  );
}

export function reapplySelectedEmployeeChanges(
  latest: Readonly<Record<string, unknown>>,
  attempted: Readonly<Record<string, unknown>>,
  selectedFields: readonly string[],
): Readonly<Record<string, unknown>> {
  return reapplyConflictChanges(
    latest,
    attempted,
    selectedFields.filter((field) =>
      employeeFormComparableFields.includes(field),
    ),
  );
}

export const employeeFormConflictPolicy = Object.freeze({
  optimisticVersion: false,
  onConflict: "reload-latest-compare-explicit-reapply",
  blindReplay: false,
});
