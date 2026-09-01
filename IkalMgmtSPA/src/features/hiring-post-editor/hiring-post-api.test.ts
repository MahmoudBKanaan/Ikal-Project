import { describe, expect, it, vi } from "vitest";
import type { HttpTransport } from "@shared/api/client/transport";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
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
        path: generatedOperationPath("createRecruitmentJob"),
        method: "POST",
        body: JSON.stringify(input),
        retryMode: "none",
      }),
    );
    expect(request.mock.calls[1]?.[0]).toEqual(
      expect.objectContaining({
        path: generatedOperationPath("updateRecruitmentJob", {
          path: { id: "job/id" },
        }),
        method: "PATCH",
        retryMode: "none",
      }),
    );
  });

  it("includes staged questions in the same new-job request", async () => {
    const request = vi.fn().mockResolvedValue({});
    const client = new HiringPostClient(
      { request } as unknown as HttpTransport,
      () => "en",
    );

    const stagedQuestion = {
      id: "draft-question",
      jobPostId: "new",
      promptEn: "Why Ikal?",
      promptAr: "لماذا إكال؟",
      responseType: "LONG_TEXT" as const,
      required: true,
      options: [],
      sortOrder: 17,
      version: 0,
    };

    await client.create(input, [stagedQuestion]);

    const firstRequest = request.mock.calls[0]?.[0] as
      { readonly body: string } | undefined;
    expect(JSON.parse(firstRequest?.body ?? "null")).toEqual({
      ...input,
      titleEn: "Test job",
      questions: [
        {
          promptEn: "Why Ikal?",
          promptAr: "لماذا إكال؟",
          responseType: "LONG_TEXT",
          required: true,
          options: [],
          sortOrder: 0,
        },
      ],
    });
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
      updateLifecycleFields: "content-scope-dates-questions-with-version",
      publish: "dedicated-versioned-endpoint",
      close: "dedicated-versioned-endpoint",
      archive: "dedicated-versioned-endpoint",
      closeActiveApplicationWarning: "confirmed-explicit-lifecycle-transition",
    });
    expect(hiringPostPreviewPolicy).toEqual({
      draftSource: "protected-server-public-projection",
      anonymousDraftRequest: false,
      publicEndpoint: "published-only",
      managementProtectedPreviewEndpoint: "present",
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
