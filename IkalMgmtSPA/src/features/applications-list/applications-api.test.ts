import { describe, expect, it, vi } from "vitest";
import type { HttpTransport } from "@shared/api/client/transport";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { ApplicationsListClient } from "./api";
import { Permission } from "@shared/permissions/permission-catalogue";
import { defaultApplicationFilters } from "./model";
import {
  applicationCvPolicy,
  applicationQueuePolicy,
  clearApplicationReturnFilters,
  consumeApplicationReturnFilters,
  mayNavigateToApplicationDetail,
  mayUseApplicationDetailRoute,
  preserveApplicationReturnFilters,
} from "./queue-policy";

const id = "00000000-0000-4000-8000-000000000001";

describe("Applications queue contracts", () => {
  it("uses the recruitment search operation with encoded server filters and safe-read retry", async () => {
    const request = vi.fn().mockResolvedValue({});
    const client = new ApplicationsListClient(
      { request } as unknown as HttpTransport,
      () => "ar",
    );
    await client.search({
      ...defaultApplicationFilters,
      jobPostId: id,
      status: "UNDER_REVIEW",
      hasCv: true,
      cvScanStatus: "CLEAN",
      hasInterview: false,
      interviewStatus: null,
      page: 2,
      size: 20,
    });
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        path: generatedOperationPath("searchRecruitmentApplications", {
          query: {
            jobPostId: id,
            status: "UNDER_REVIEW",
            hasCv: true,
            cvScanStatus: "CLEAN",
            hasInterview: false,
            interviewStatus: null,
            page: 2,
            size: 20,
            sortBy: "submittedAt",
            sortDirection: "DESC",
          },
        }),
        locale: "ar",
        method: "GET",
        retryMode: "safe-read",
      }),
    );
    expect(generatedOperationPath("searchRecruitmentApplications")).not.toBe(
      generatedOperationPath("searchOrders"),
    );
  });

  it("records list PII, boundedness, sorting, and CV boundaries", () => {
    expect(applicationQueuePolicy).toEqual({
      contactSource: "backend-masked-projection",
      fullDetailFetchForRows: false,
      jobFilter: "server-supported",
      statusFilter: "server-supported",
      cvFilter: "server-supported",
      interviewFilter: "server-supported",
      shortlistState: "server-status-SHORTLISTED",
      textSearch: "unsupported-no-server-parameter",
      sorting: "server-allowlist-submittedAt-status-applicantName",
      stableSortTiebreaker: "id-desc",
      boundedResults: "server-page-max-100",
      cvIndicator: "cvPresent-and-safe-scan-state",
    });
    expect(applicationCvPolicy).toEqual({
      listFetchesCv: false,
      listFetchesFileStatus: false,
      scanPendingState: "server-cvScanStatus-PENDING",
      rejectedState: "server-cvScanStatus-REJECTED",
      signedUrlInList: false,
      signedUrlPersistence: false,
      detailDownload: "on-demand-server-authorized-only",
    });
  });

  it("allows detail navigation only for exact permission, enabled route, and UUID", () => {
    expect(
      mayUseApplicationDetailRoute({
        effectivePermissions: new Set([Permission.RecruitmentApplicationRead]),
        detailRouteEnabled: true,
      }),
    ).toBe(true);
    expect(
      mayNavigateToApplicationDetail({
        applicationId: id,
        effectivePermissions: new Set([Permission.RecruitmentApplicationRead]),
        detailRouteEnabled: true,
      }),
    ).toBe(true);
    expect(
      mayNavigateToApplicationDetail({
        applicationId: id,
        effectivePermissions: new Set([Permission.RecruitmentManage]),
        detailRouteEnabled: true,
      }),
    ).toBe(false);
    expect(
      mayNavigateToApplicationDetail({
        applicationId: "not-an-id",
        effectivePermissions: new Set([Permission.RecruitmentApplicationRead]),
        detailRouteEnabled: true,
      }),
    ).toBe(false);
    expect(
      mayNavigateToApplicationDetail({
        applicationId: id,
        effectivePermissions: new Set([Permission.RecruitmentApplicationRead]),
        detailRouteEnabled: false,
      }),
    ).toBe(false);
  });

  it("preserves return filters in memory once and clears them safely", () => {
    clearApplicationReturnFilters();
    const filters = {
      ...defaultApplicationFilters,
      jobPostId: id,
      status: "SHORTLISTED",
      hasCv: true,
    } as const;
    preserveApplicationReturnFilters(filters);
    expect(consumeApplicationReturnFilters()).toEqual(filters);
    expect(consumeApplicationReturnFilters()).toBeNull();
    preserveApplicationReturnFilters(filters);
    clearApplicationReturnFilters();
    expect(consumeApplicationReturnFilters()).toBeNull();
  });
});
