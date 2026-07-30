import {
  compareConflictVersions,
  reapplyConflictChanges,
  type ConflictDifference,
} from "@shared/forms/conflict";
import { shouldAllowNavigation } from "@shared/forms/unsaved-changes";

export const itemEditorComparableFields = Object.freeze([
  "menuCategoryId",
  "productId",
  "displayNameEn",
  "displayNameAr",
  "descriptionEn",
  "descriptionAr",
  "imageFileId",
  "estimatedPrepMinutes",
  "preparationStation",
]);

export function allowItemEditorNavigation(
  isDirty: boolean,
  confirmDiscard: () => boolean,
): boolean {
  return shouldAllowNavigation(isDirty, confirmDiscard);
}

export function compareItemEditorConflict(
  attempted: Readonly<Record<string, unknown>>,
  latest: Readonly<Record<string, unknown>>,
): readonly ConflictDifference[] {
  return compareConflictVersions(attempted, latest, itemEditorComparableFields);
}

export function reapplySelectedItemChanges(
  latest: Readonly<Record<string, unknown>>,
  attempted: Readonly<Record<string, unknown>>,
  selectedFields: readonly string[],
): Readonly<Record<string, unknown>> {
  const allowed = selectedFields.filter((field) =>
    itemEditorComparableFields.includes(field),
  );
  return reapplyConflictChanges(latest, attempted, allowed);
}
