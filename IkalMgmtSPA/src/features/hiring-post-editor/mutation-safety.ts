import type { QueryClient } from "@tanstack/react-query";
import type { CurrentScope } from "@shared/scope/current-scope";
import { hiringPostQueryKey } from "./model";

export const hiringPostLifecyclePolicy = Object.freeze({
  createStatus: "server-owned-DRAFT",
  updateLifecycleFields: "unsupported-content-only-request",
  publish: "unsupported-no-explicit-endpoint",
  close: "unsupported-no-explicit-endpoint",
  closeActiveApplicationWarning: "blocked-no-applicant-count-or-preview",
  applicationHistory: "backend-foreign-key-preserved-no-ui-contract",
  automaticRetry: false,
  duplicateSubmission: "disable-while-pending",
  conflict: "backend-no-version-reload-before-explicit-reapply",
});

export const hiringPostPreviewPolicy = Object.freeze({
  draftSource: "current-management-form-only",
  anonymousDraftRequest: false,
  publicEndpoint: "published-only",
  managementProtectedPreviewEndpoint: "absent",
  previewLabel: "management-preview-not-public",
  mobileAndDesktopEquivalent: true,
});

export async function invalidateAfterHiringPostMutation(
  client: Pick<QueryClient, "invalidateQueries">,
  scope: CurrentScope,
  jobId: string,
): Promise<void> {
  const dimensions = hiringPostQueryKey(scope, jobId).slice(2, 7);
  for (const queryKey of [
    hiringPostQueryKey(scope, jobId),
    ["recruitment", "jobs", ...dimensions],
    ["public", "jobs", jobId],
  ]) {
    await client.invalidateQueries({ queryKey, refetchType: "active" });
  }
}
