import { describe, expect, it, vi } from "vitest";
import type { HttpTransport } from "@shared/api/client/transport";
import { ApplicationsListClient } from "./api";
import {
  applicationCvPolicy,
  applicationQueuePolicy,
  clearApplicationReturnFilters,
  consumeApplicationReturnFilters,
  mayNavigateToApplicationDetail,
  preserveApplicationReturnFilters,
} from "./queue-policy";

const id = "00000000-0000-4000-8000-000000000001";

describe("Applications queue contracts", () => {
  it("uses exact encoded server filters and safe-read retry", async () => {
    const request = vi.fn().mockResolvedValue({});
    const client = new ApplicationsListClient(
      { request } as unknown as HttpTransport,
      () => "ar",
    );
    await client.search({ jobPostId: id, status: "UNDER_REVIEW" });
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        path: `/api/v1/recruitment/applications?jobPostId=${id}&status=UNDER_REVIEW`,
        locale: "ar",
        method: "GET",
        retryMode: "safe-read",
      }),
    );
  });

  it("records list PII, boundedness, sorting, and CV boundaries", () => {
    expect(applicationQueuePolicy).toEqual({
      contactSource: "backend-full-current-contract-masked-immediately",
      fullDetailFetchForRows: false,
      jobFilter: "server-supported",
      statusFilter: "server-supported",
      shortlistState: "server-status-SHORTLISTED",
      textSearch: "unsupported-no-server-parameter",
      sorting: "unsupported-no-server-parameter",
      boundedResults: "blocked-unbounded-list-contract",
      cvIndicator: "unsupported-detail-only-cv-id",
    });
    expect(applicationCvPolicy).toEqual({
      listFetchesCv: false,
      listFetchesFileStatus: false,
      scanPendingState: "blocked-no-list-file-status",
      rejectedState: "blocked-no-list-file-status",
      signedUrlInList: false,
      signedUrlPersistence: false,
      detailDownload: "on-demand-server-authorized-only",
    });
  });

  it("allows detail navigation only for exact permission, enabled route, and UUID", () => {
    expect(
      mayNavigateToApplicationDetail({
        applicationId: id,
        effectivePermissions: new Set(["recruitment.application.read"]),
        detailRouteEnabled: true,
      }),
    ).toBe(true);
    expect(
      mayNavigateToApplicationDetail({
        applicationId: id,
        effectivePermissions: new Set(["recruitment.manage"]),
        detailRouteEnabled: true,
      }),
    ).toBe(false);
    expect(
      mayNavigateToApplicationDetail({
        applicationId: "not-an-id",
        effectivePermissions: new Set(["recruitment.application.read"]),
        detailRouteEnabled: true,
      }),
    ).toBe(false);
  });

  it("preserves return filters in memory once and clears them safely", () => {
    clearApplicationReturnFilters();
    const filters = { jobPostId: id, status: "SHORTLISTED" } as const;
    preserveApplicationReturnFilters(filters);
    expect(consumeApplicationReturnFilters()).toEqual(filters);
    expect(consumeApplicationReturnFilters()).toBeNull();
    preserveApplicationReturnFilters(filters);
    clearApplicationReturnFilters();
    expect(consumeApplicationReturnFilters()).toBeNull();
  });
});
