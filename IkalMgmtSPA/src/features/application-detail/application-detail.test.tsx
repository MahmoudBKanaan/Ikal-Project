import { render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { ApplicationDetailPage } from "./ApplicationDetailPage";
import {
  adaptApplicationDetail,
  adaptApplicationStatusChangeResult,
  applicationDetailAccess,
  applicationDetailContract,
  applicationDetailDisplayPolicy,
  applicationDetailPrivacyPolicy,
  applicationDetailQueryKey,
  applicationDetailSections,
  applicationStatusChangePolicy,
  createApplicationStatusChangeRequest,
  cvDownloadAvailabilityFromFailure,
} from "./model";
import { changeApplicationStatus, downloadApplicationCv } from "./operations";

const id = "00000000-0000-4000-8000-000000000001";
const jobId = "00000000-0000-4000-8000-000000000002";
const cvId = "00000000-0000-4000-8000-000000000003";
const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;
const payload = {
  id,
  jobPostId: jobId,
  applicantName: "متقدم اختبار",
  applicantEmail: "applicant@example.invalid",
  applicantPhone: "+966500001234",
  cvFileId: cvId,
  coverLetter: "خطاب تقديم اختباري",
  status: "UNDER_REVIEW",
  submittedAt: "2026-07-30T12:00:00Z",
};

describe("Application Detail foundation", () => {
  it("strictly adapts the restricted detail projection", () => {
    expect(adaptApplicationDetail(payload)).toEqual({
      id,
      jobPostId: jobId,
      applicantName: "متقدم اختبار",
      applicantEmail: "applicant@example.invalid",
      applicantPhone: "+966500001234",
      cvFileId: cvId,
      coverLetter: "خطاب تقديم اختباري",
      status: "UNDER_REVIEW",
      submittedAt: "2026-07-30T12:00:00Z",
    });
    expect(() =>
      adaptApplicationDetail({ ...payload, status: "INVENTED" }),
    ).toThrow();
  });

  it("keeps read, manage and purpose-aware CV controls independent", () => {
    expect(
      applicationDetailAccess(
        new Set(["recruitment.application.read", "recruitment.manage"]),
      ),
    ).toEqual({
      mayRead: true,
      mayChangeStatus: true,
      mayRequestCvDownload: true,
    });
    expect(applicationDetailAccess(new Set(["recruitment.manage"]))).toEqual({
      mayRead: false,
      mayChangeStatus: true,
      mayRequestCvDownload: false,
    });
  });

  it("keys detail by every scope dimension and application ID", () => {
    expect(applicationDetailQueryKey(scope, id)).toEqual([
      "recruitment",
      "application-detail",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
      id,
    ]);
  });

  it("records privacy, CV authorization, scan, and display boundaries", () => {
    expect(applicationDetailContract).toMatchObject({
      restrictedDetail: true,
      jobSummary: false,
      cvFileId: true,
      cvScanState: false,
      statusMutation: true,
      statusHistory: false,
      internalNotes: false,
      auditInformation: false,
      detailReadIsServerAudited: true,
      optimisticVersion: false,
    });
    expect(applicationDetailPrivacyPolicy.signedUrlPersistenceAllowed).toBe(
      false,
    );
    expect(applicationDetailPrivacyPolicy.persistentCacheAllowed).toBe(false);
    expect(applicationDetailPrivacyPolicy.prefetchAllowed).toBe(false);
    expect(applicationDetailPrivacyPolicy.browserStorageAllowed).toBe(false);
    expect(applicationDetailSections).toEqual({
      applicantDetail: "available",
      jobSummary: "contract-required",
      coverLetter: "available",
      statusTimeline: "contract-required",
      internalNotes: "policy-and-contract-required",
      auditInformation: "contract-required",
    });
    expect(applicationDetailDisplayPolicy).toMatchObject({
      bidiIsolation: true,
      timeZone: "Asia/Riyadh",
      currency: "not-applicable-no-money-field",
    });
  });

  it("renders authorized PII, bilingual metadata and independent actions", () => {
    const application = adaptApplicationDetail(payload);
    const { rerender } = render(
      <ApplicationDetailPage
        applicationId={id}
        locale="en"
        scope={scope}
        state={{
          kind: "success",
          application,
          canChangeStatus: false,
          canDownloadCv: true,
        }}
        fileAdapterAvailable
      />,
    );
    expect(
      screen.getByRole("heading", { name: "Application detail" }),
    ).toBeVisible();
    expect(screen.getByText("applicant@example.invalid").tagName).toBe("BDI");
    expect(
      screen.getByRole("combobox", { name: "Change status" }),
    ).toBeDisabled();
    expect(
      screen.getByRole("button", { name: "Request secure download" }),
    ).toBeEnabled();
    expect(screen.getByText(/Job summary, timeline, notes/u)).toBeVisible();
    rerender(
      <ApplicationDetailPage applicationId={id} locale="ar" scope={scope} />,
    );
    expect(
      screen.getByRole("heading", { name: "تفاصيل طلب التوظيف" }),
    ).toBeVisible();
  });

  it("does not render applicant payloads in non-success states", () => {
    render(
      <ApplicationDetailPage
        applicationId={id}
        locale="en"
        scope={scope}
        state={{ kind: "permission-limited" }}
      />,
    );
    expect(screen.queryByText(payload.applicantEmail)).not.toBeInTheDocument();
    expect(screen.queryByText(payload.coverLetter)).not.toBeInTheDocument();
  });

  it("requests and consumes a fresh signed CV grant without returning it", async () => {
    const requestSignedDownload = vi.fn().mockResolvedValue({
      downloadUrl: "https://private.invalid/short-lived",
      expiresAt: "2030-01-01T00:00:00Z",
    });
    const openDownload = vi.fn();
    await expect(
      downloadApplicationCv(cvId, {
        requestSignedDownload,
        openDownload,
        now: () => Date.parse("2029-01-01T00:00:00Z"),
      }),
    ).resolves.toBeUndefined();
    expect(requestSignedDownload).toHaveBeenCalledOnce();
    expect(openDownload).toHaveBeenCalledOnce();
  });

  it("validates, confirms and adapts status mutation results", async () => {
    const confirm = vi.fn().mockResolvedValue(true);
    const changeStatus = vi.fn().mockResolvedValue({
      applicationId: id,
      status: "SHORTLISTED",
      changedAt: "2026-07-30T13:00:00Z",
    });
    await expect(
      changeApplicationStatus(id, "SHORTLISTED", { confirm, changeStatus }),
    ).resolves.toEqual({
      applicationId: id,
      status: "SHORTLISTED",
      changedAt: "2026-07-30T13:00:00Z",
    });
    expect(changeStatus).toHaveBeenCalledWith(id, { status: "SHORTLISTED" });
    expect(() => createApplicationStatusChangeRequest("INVENTED")).toThrow();
    expect(() =>
      adaptApplicationStatusChangeResult({
        applicationId: id,
        status: "INVENTED",
        changedAt: "2026-07-30T13:00:00Z",
      }),
    ).toThrow();
  });

  it("does not mutate when confirmation is declined", async () => {
    const changeStatus = vi.fn();
    await expect(
      changeApplicationStatus(id, "REJECTED", {
        confirm: () => false,
        changeStatus,
      }),
    ).resolves.toBeNull();
    expect(changeStatus).not.toHaveBeenCalled();
  });

  it("maps scan, deactivation and authorization failures safely", () => {
    expect(
      cvDownloadAvailabilityFromFailure({
        code: "upload.file.scan_pending",
      }),
    ).toBe("scan-pending");
    expect(
      cvDownloadAvailabilityFromFailure({ code: "upload.file.scan_failed" }),
    ).toBe("scan-failed");
    expect(cvDownloadAvailabilityFromFailure({ status: 404 })).toBe(
      "deactivated",
    );
    expect(cvDownloadAvailabilityFromFailure({ status: 403 })).toBe(
      "permission-limited",
    );
    expect(applicationStatusChangePolicy).toMatchObject({
      confirmationRequired: true,
      reasonSupportedByBackend: false,
      notificationResultReturned: false,
      automaticRetryAllowed: false,
    });
  });

  it.each([
    ["loading", "Loading application", "status", "true"],
    ["empty", "No application detail", "status", null],
    ["filtered-empty", "No matching application", "status", null],
    ["permission-limited", "Application access is unavailable", "status", null],
    ["validation", "Application validation failed", "alert", null],
    ["conflict", "Application changed on the server", "alert", null],
    ["rate-limited", "Too many requests", "alert", null],
    ["integration-error", "Recruitment service is unavailable", "alert", null],
    ["offline", "You are offline", "alert", null],
    ["disabled", "Application Detail is unavailable", "status", null],
    ["submitting", "Updating application", "status", "true"],
    ["not-found", "Page unavailable", "alert", null],
  ] as const)("renders the %s state accessibly", (kind, text, role, busy) => {
    render(
      <ApplicationDetailPage
        applicationId={id}
        locale="en"
        scope={scope}
        state={{ kind }}
      />,
    );
    const region = screen.getByRole(role);
    expect(region).toHaveTextContent(text);
    if (busy) expect(region).toHaveAttribute("aria-busy", busy);
  });
});
