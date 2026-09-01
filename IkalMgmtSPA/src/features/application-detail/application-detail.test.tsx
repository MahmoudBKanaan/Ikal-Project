import { render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { ApplicationDetailPage } from "./ApplicationDetailPage";
import {
  adaptApplicationDetail,
  adaptApplicantCommunication,
  adaptApplicationCvScan,
  adaptApplicationStatusChangeResult,
  applicationDetailAccess,
  applicationDetailContract,
  applicationDetailDisplayPolicy,
  applicationDetailPrivacyPolicy,
  applicationDetailQueryKey,
  applicationDetailSections,
  applicationStatusChangePolicy,
  allowedApplicationStatusTargets,
  communicationDeliveryClaim,
  createApplicationStatusChangeRequest,
  cvDownloadAvailabilityFromFailure,
  statusChangeNotifiesApplicant,
} from "./model";
import {
  changeApplicationStatus,
  downloadApplicationCv,
  statusChangeConsequence,
} from "./operations";
import { Permission } from "@shared/permissions/permission-catalogue";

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
const readSession = {
  userId: "user",
  ikalCompanyId: "company",
  userType: "INTERNAL",
  status: "ACTIVE",
  mfaEnabled: true,
  effectivePermissions: [Permission.RecruitmentApplicationRead],
  resolvedScopes: [],
} as const;
const sensitiveSession = {
  ...readSession,
  effectivePermissions: [
    Permission.RecruitmentApplicationRead,
    Permission.RecruitmentApplicationSensitiveRead,
    Permission.FileSensitiveDownload,
  ],
} as const;
const manageSession = {
  ...readSession,
  effectivePermissions: [
    Permission.RecruitmentApplicationRead,
    Permission.RecruitmentApplicationSensitiveRead,
    Permission.RecruitmentApplicationManage,
    Permission.RecruitmentManage,
    Permission.FileSensitiveDownload,
  ],
} as const;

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
    expect(
      adaptApplicationDetail({ ...payload, cvFileId: null, coverLetter: null }),
    ).toMatchObject({ cvFileId: null, coverLetter: null });
  });

  it("keeps read, manage, sensitive, notes and CV controls independent", () => {
    expect(
      applicationDetailAccess(
        new Set([
          Permission.RecruitmentApplicationRead,
          Permission.RecruitmentApplicationManage,
        ]),
      ),
    ).toMatchObject({
      mayRead: true,
      mayChangeStatus: true,
      mayReadIdentity: false,
      mayRequestCvDownload: false,
      mayWriteNotes: false,
      mayReadInterviews: true,
      mayCommunicate: true,
    });
    expect(
      applicationDetailAccess(
        new Set([Permission.RecruitmentApplicationManage]),
      ),
    ).toMatchObject({
      mayRead: false,
      mayChangeStatus: true,
      mayRequestCvDownload: false,
    });
    expect(
      applicationDetailAccess(
        new Set([
          Permission.RecruitmentApplicationRead,
          Permission.RecruitmentApplicationSensitiveRead,
          Permission.FileSensitiveDownload,
        ]),
      ),
    ).toMatchObject({
      mayReadIdentity: true,
      mayReadAnswers: true,
      mayReadCv: true,
      mayRequestCvDownload: true,
      mayChangeStatus: false,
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
    expect(applicationDetailPrivacyPolicy.crossScopeExistenceDisclosure).toBe(
      false,
    );
    expect(applicationDetailPrivacyPolicy.concealedNotFound).toBe(true);
  });

  it("records privacy, CV authorization, scan, and display boundaries", () => {
    expect(applicationDetailContract).toMatchObject({
      restrictedDetail: true,
      cvFileId: true,
      cvScanState: true,
      statusMutation: true,
      statusHistory: false,
      internalNotes: true,
      questionAnswersProjection: false,
      communicationListProjection: false,
      detailReadIsServerAudited: true,
      cvDownloadIsServerAudited: true,
    });
    expect(applicationDetailPrivacyPolicy.signedUrlPersistenceAllowed).toBe(
      false,
    );
    expect(applicationDetailSections).toMatchObject({
      identity: "separately-permissioned",
      answers: "separately-permissioned",
      cv: "separately-permissioned",
      notes: "separately-permissioned",
      interviews: "separately-permissioned",
      timeline: "separately-permissioned",
      communication: "separately-permissioned",
    });
    expect(applicationDetailDisplayPolicy).toMatchObject({
      bidiIsolation: true,
      timeZone: "Asia/Riyadh",
    });
  });

  it("renders separately permissioned sections for sensitive read", () => {
    const application = adaptApplicationDetail(payload);
    const access = applicationDetailAccess(
      new Set(sensitiveSession.effectivePermissions),
    );
    render(
      <ApplicationDetailPage
        applicationId={id}
        locale="en"
        scope={scope}
        session={sensitiveSession}
        state={{
          kind: "success",
          application,
          canChangeStatus: false,
          canDownloadCv: true,
          access,
        }}
        fileAdapterAvailable
      />,
    );
    expect(
      screen.getByRole("heading", { name: "Application detail" }),
    ).toBeVisible();
    expect(
      screen.queryByRole("heading", { name: "Activation status" }),
    ).not.toBeInTheDocument();
    expect(screen.getByText("applicant@example.invalid").tagName).toBe("BDI");
    expect(screen.getByText("خطاب تقديم اختباري")).toBeVisible();
    expect(
      screen.getByRole("combobox", { name: "Change status" }),
    ).toBeDisabled();
    expect(
      screen.getByRole("button", { name: "Request secure download" }),
    ).toBeEnabled();
    expect(
      screen.getByRole("heading", { name: "Internal notes" }),
    ).toBeVisible();
    expect(screen.getByRole("heading", { name: "Identity" })).toBeVisible();
    expect(screen.getByRole("heading", { name: "Answers" })).toBeVisible();
    expect(screen.getByRole("heading", { name: "Timeline" })).toBeVisible();
    expect(
      document.querySelectorAll(".application-detail-section-card"),
    ).toHaveLength(7);
    expect(
      document.querySelector('[data-section="interviews"]'),
    ).toHaveAttribute("data-section-allowed", "false");
    expect(
      document.querySelector('[data-section="communication"]'),
    ).toHaveAttribute("data-section-allowed", "false");
  });

  it("conceals identity, answers and CV without sensitive read", () => {
    const application = adaptApplicationDetail(payload);
    const access = applicationDetailAccess(
      new Set(readSession.effectivePermissions),
    );
    render(
      <ApplicationDetailPage
        applicationId={id}
        locale="en"
        scope={scope}
        session={readSession}
        state={{
          kind: "success",
          application,
          canChangeStatus: false,
          canDownloadCv: false,
          access,
        }}
        fileAdapterAvailable
      />,
    );
    expect(
      screen.queryByText("applicant@example.invalid"),
    ).not.toBeInTheDocument();
    expect(screen.queryByText("خطاب تقديم اختباري")).not.toBeInTheDocument();
    expect(
      screen.queryByRole("button", { name: "Request secure download" }),
    ).not.toBeInTheDocument();
    expect(document.querySelector('[data-section="identity"]')).toHaveAttribute(
      "data-section-allowed",
      "false",
    );
    expect(document.querySelector('[data-section="timeline"]')).toHaveAttribute(
      "data-section-allowed",
      "true",
    );
  });

  it("shows notes write, interviews and communication only with manage permissions", () => {
    const application = adaptApplicationDetail(payload);
    const access = applicationDetailAccess(
      new Set(manageSession.effectivePermissions),
    );
    render(
      <ApplicationDetailPage
        applicationId={id}
        locale="en"
        scope={scope}
        session={manageSession}
        state={{
          kind: "success",
          application,
          canChangeStatus: true,
          canDownloadCv: true,
          access,
        }}
        fileAdapterAvailable
        onCreateNote={vi.fn()}
        onCreateInterview={vi.fn()}
        onSendCommunication={vi.fn()}
        onChangeStatus={vi.fn()}
      />,
    );
    expect(screen.getByRole("button", { name: "Add note" })).toBeVisible();
    expect(
      screen.getByRole("button", { name: "Schedule interview" }),
    ).toBeVisible();
    expect(screen.getByRole("button", { name: "Send" })).toBeVisible();
    expect(
      screen.getByRole("combobox", { name: "Change status" }),
    ).toBeEnabled();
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

  it("conceals not-found without disclosing the application", () => {
    render(
      <ApplicationDetailPage
        applicationId={id}
        locale="en"
        scope={scope}
        state={{ kind: "not-found" }}
      />,
    );
    expect(screen.getByRole("alert")).toHaveTextContent("Page unavailable");
    expect(screen.queryByText(payload.applicantEmail)).not.toBeInTheDocument();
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

  it("maps scan projection and download failures safely", () => {
    expect(
      adaptApplicationCvScan({
        fileId: cvId,
        scanStatus: "CLEAN",
        status: "ACTIVE",
        downloadable: true,
      }).availability,
    ).toBe("available");
    expect(
      adaptApplicationCvScan({
        fileId: cvId,
        scanStatus: "PENDING",
        status: "PENDING",
        downloadable: false,
      }).availability,
    ).toBe("scan-pending");
    expect(
      cvDownloadAvailabilityFromFailure({
        code: "upload.file.scan_pending",
      }),
    ).toBe("scan-pending");
    expect(cvDownloadAvailabilityFromFailure({ status: 403 })).toBe(
      "permission-limited",
    );
  });

  it("validates allowed transitions and applicant-visible notification policy", async () => {
    expect(allowedApplicationStatusTargets("UNDER_REVIEW")).toEqual([
      "SHORTLISTED",
      "REJECTED",
      "WITHDRAWN",
    ]);
    expect(allowedApplicationStatusTargets("ACCEPTED")).toEqual([]);
    expect(statusChangeNotifiesApplicant("SHORTLISTED")).toBe(true);
    expect(statusChangeNotifiesApplicant("UNDER_REVIEW")).toBe(false);
    expect(statusChangeConsequence("REJECTED", false)).toContain(
      "notify the applicant",
    );
    expect(statusChangeConsequence("WITHDRAWN", false)).toContain(
      "without an applicant-visible notification",
    );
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
    expect(applicationStatusChangePolicy).toMatchObject({
      confirmationRequired: true,
      notificationResultReturned: false,
      frontendMustNotClaimDelivery: true,
    });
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

  it("treats queued applicant communication as not delivered", () => {
    const receipt = adaptApplicantCommunication({
      id: "00000000-0000-4000-8000-000000000009",
      applicationId: id,
      channel: "EMAIL",
      subjectEn: "Update",
      subjectAr: "تحديث",
      bodyEn: "Body",
      bodyAr: "نص",
      status: "QUEUED",
      queuedAt: "2026-07-30T13:00:00Z",
    });
    expect(communicationDeliveryClaim(receipt.status)).toBe(
      "queued-not-delivered",
    );
    const access = applicationDetailAccess(
      new Set(manageSession.effectivePermissions),
    );
    render(
      <ApplicationDetailPage
        applicationId={id}
        locale="en"
        scope={scope}
        session={manageSession}
        state={{
          kind: "success",
          application: adaptApplicationDetail(payload),
          canChangeStatus: true,
          canDownloadCv: false,
          access,
          lastCommunication: receipt,
        }}
      />,
    );
    expect(screen.getByText(/Message queued/u)).toBeVisible();
    expect(screen.getByText(/not confirmed/u)).toBeVisible();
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
