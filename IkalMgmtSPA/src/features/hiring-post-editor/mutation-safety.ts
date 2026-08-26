import type { QueryClient } from "@tanstack/react-query";
import type { CurrentScope } from "@shared/scope/current-scope";
import { hiringPostQueryKey } from "./model";

export const hiringPostLifecyclePolicy = Object.freeze({
  createStatus: "server-owned-DRAFT",
  updateLifecycleFields: "content-scope-dates-questions-with-version",
  publish: "dedicated-versioned-endpoint",
  close: "dedicated-versioned-endpoint",
  archive: "dedicated-versioned-endpoint",
  closeActiveApplicationWarning: "confirmed-explicit-lifecycle-transition",
  applicationHistory: "backend-foreign-key-preserved-no-ui-contract",
  automaticRetry: false,
  duplicateSubmission: "disable-while-pending",
  conflict: "backend-versioned-preserve-draft-before-explicit-reapply",
});

export const hiringPostPreviewPolicy = Object.freeze({
  draftSource: "protected-server-public-projection",
  anonymousDraftRequest: false,
  publicEndpoint: "published-only",
  managementProtectedPreviewEndpoint: "present",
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
