import { describe, expect, it, vi } from "vitest";
import type { HttpTransport } from "@shared/api/client/transport";
import { HiringPostClient } from "./api";
import {
  hiringPostLifecyclePolicy,
  hiringPostPreviewPolicy,
  invalidateAfterHiringPostMutation,
} from "./mutation-safety";
import { validateHiringPostInput, type HiringPostInput } from "./validation";

const id = "00000000-0000-4000-8000-000000000001";
const input: HiringPostInput = {
  titleEn: "Test job",
  titleAr: "وظيفة اختبار",
  descriptionEn: "Description",
  descriptionAr: "الوصف",
  requirementsEn: "Requirements",
  requirementsAr: "المتطلبات",
  jobType: "FULL_TIME",
};
const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

describe("Hiring Post API and safety", () => {
  it("uses exact create/update operations without automatic retry", async () => {
    const request = vi.fn().mockResolvedValue({});
    const client = new HiringPostClient(
      { request } as unknown as HttpTransport,
      () => "en",
    );
    await client.create(input);
    await client.update("job/id", input);
    expect(request.mock.calls[0]?.[0]).toEqual(
      expect.objectContaining({
        path: "/api/v1/recruitment/jobs",
        method: "POST",
        body: JSON.stringify(input),
        retryMode: "none",
      }),
    );
    expect(request.mock.calls[1]?.[0]).toEqual(
      expect.objectContaining({
        path: "/api/v1/recruitment/jobs/job%2Fid",
        method: "PATCH",
        retryMode: "none",
      }),
    );
  });

  it("matches backend Unicode lengths, required fields and control-character rules", () => {
    expect(validateHiringPostInput(input)).toEqual({});
    expect(
      validateHiringPostInput({
        ...input,
        titleAr: " ",
        titleEn: "x".repeat(256),
        descriptionEn: "bad\u0000value",
      }),
    ).toEqual({
      titleEn: "too-long",
      titleAr: "required",
      descriptionEn: "control-character",
    });
  });

  it("records server-owned lifecycle and protected-preview boundaries", () => {
    expect(hiringPostLifecyclePolicy).toMatchObject({
      createStatus: "server-owned-DRAFT",
      updateLifecycleFields: "unsupported-content-only-request",
      publish: "unsupported-no-explicit-endpoint",
      close: "unsupported-no-explicit-endpoint",
      closeActiveApplicationWarning: "blocked-no-applicant-count-or-preview",
    });
    expect(hiringPostPreviewPolicy).toEqual({
      draftSource: "current-management-form-only",
      anonymousDraftRequest: false,
      publicEndpoint: "published-only",
      managementProtectedPreviewEndpoint: "absent",
      previewLabel: "management-preview-not-public",
      mobileAndDesktopEquivalent: true,
    });
  });

  it("invalidates editor, management list, and public published projection", async () => {
    const invalidateQueries = vi.fn(() => Promise.resolve());
    await invalidateAfterHiringPostMutation(
      { invalidateQueries } as never,
      scope,
      id,
    );
    expect(invalidateQueries).toHaveBeenCalledTimes(3);
    expect(invalidateQueries).toHaveBeenLastCalledWith({
      queryKey: ["public", "jobs", id],
      refetchType: "active",
    });
  });
});
