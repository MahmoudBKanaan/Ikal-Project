import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { ApplicationsListPage } from "./ApplicationsListPage";
import {
  adaptApplicationListItem,
  applicationsAccess,
  applicationsContract,
  applicationsDisplayPolicy,
  applicationsPrivacyPolicy,
  applicationsQueryKey,
} from "./model";

const id = "00000000-0000-4000-8000-000000000001";
const jobId = "00000000-0000-4000-8000-000000000002";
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
  status: "SHORTLISTED",
  submittedAt: "2026-07-30T12:00:00Z",
};

describe("Applications List foundation", () => {
  it("adapts a privacy-minimal row and immediately masks contacts", () => {
    expect(adaptApplicationListItem(payload)).toEqual({
      id,
      jobPostId: jobId,
      applicantName: "متقدم اختبار",
      maskedEmail: "a***@example.invalid",
      maskedPhone: "***1234",
      status: "SHORTLISTED",
      submittedAt: "2026-07-30T12:00:00Z",
    });
    expect(() =>
      adaptApplicationListItem({ ...payload, status: "INVENTED" }),
    ).toThrow();
  });

  it("uses only the exact application-read guard", () => {
    expect(
      applicationsAccess(new Set(["recruitment.application.read"])),
    ).toEqual({ mayLoad: true });
    expect(applicationsAccess(new Set(["recruitment.manage"]))).toEqual({
      mayLoad: false,
    });
  });

  it("keys filters by every scope dimension", () => {
    expect(
      applicationsQueryKey(scope, {
        jobPostId: jobId,
        status: "SHORTLISTED",
      }),
    ).toEqual([
      "recruitment",
      "applications",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
      jobId,
      "SHORTLISTED",
    ]);
  });

  it("records contract, privacy and display boundaries", () => {
    expect(applicationsContract).toMatchObject({
      serverJobFilter: true,
      serverStatusFilter: true,
      serverPagination: false,
      cvIndicator: false,
      contactsMaskedImmediatelyByAdapter: true,
    });
    expect(applicationsPrivacyPolicy).toEqual({
      persistentCacheAllowed: false,
      rawContactInViewModel: false,
      payloadsAllowedInUrlsLogsOrAnalytics: false,
      screenshotsMayContainRealApplicantData: false,
      realApplicantDataInFixtures: false,
      clearOnLogoutOrScopeChange: true,
    });
    expect(applicationsDisplayPolicy).toMatchObject({
      bidiIsolation: true,
      timeZone: "Asia/Riyadh",
      currency: "not-applicable-no-money-field",
    });
  });

  it("renders privacy-minimal bilingual cards and Riyadh time", () => {
    const application = adaptApplicationListItem(payload);
    const { rerender } = render(
      <ApplicationsListPage
        locale="en"
        scope={scope}
        state={{ kind: "success", applications: [application] }}
      />,
    );
    expect(screen.getByRole("heading", { name: "Applications" })).toBeVisible();
    expect(screen.getByText("a***@example.invalid").tagName).toBe("BDI");
    expect(screen.getByText("***1234").tagName).toBe("BDI");
    expect(screen.queryByText("applicant@example.invalid")).toBeNull();
    rerender(<ApplicationsListPage locale="ar" scope={scope} />);
    expect(
      screen.getByRole("heading", { name: "طلبات التوظيف" }),
    ).toBeVisible();
  });

  it.each([
    ["loading", "Loading applications", "status", "true"],
    ["empty", "No applications", "status", null],
    ["filtered-empty", "No matching applications", "status", null],
    ["permission-limited", "Application access is unavailable", "status", null],
    ["validation", "Application filter validation failed", "alert", null],
    ["conflict", "Applications changed on the server", "alert", null],
    ["rate-limited", "Too many requests", "alert", null],
    ["integration-error", "Recruitment service is unavailable", "alert", null],
    ["offline", "You are offline", "alert", null],
    ["disabled", "Applications List is unavailable", "status", null],
    ["submitting", "Updating applications", "status", "true"],
    ["not-found", "Page unavailable", "alert", null],
  ] as const)("renders the %s state accessibly", (kind, text, role, busy) => {
    render(<ApplicationsListPage locale="en" scope={scope} state={{ kind }} />);
    const region = screen.getByRole(role);
    expect(region).toHaveTextContent(text);
    if (busy) expect(region).toHaveAttribute("aria-busy", busy);
  });
});
