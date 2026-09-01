import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it, vi } from "vitest";
import { ApplicationsListPage } from "./ApplicationsListPage";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  adaptApplicationListItem,
  adaptApplicationQueuePage,
  applicationFiltersAreActive,
  applicationsAccess,
  applicationsContract,
  applicationsDisplayPolicy,
  applicationsPrivacyPolicy,
  applicationsQueryKey,
  defaultApplicationFilters,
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
  maskedEmail: "a***@example.invalid",
  maskedPhone: "********1234",
  status: "SHORTLISTED",
  submittedAt: "2026-07-30T12:00:00Z",
  cvPresent: true,
  cvScanStatus: "CLEAN",
  interviewStatus: "SCHEDULED",
};

describe("Applications List foundation", () => {
  it("adapts a privacy-minimal row from the masked server projection", () => {
    expect(adaptApplicationListItem(payload)).toEqual({
      id,
      jobPostId: jobId,
      applicantName: "متقدم اختبار",
      maskedEmail: "a***@example.invalid",
      maskedPhone: "********1234",
      status: "SHORTLISTED",
      submittedAt: "2026-07-30T12:00:00Z",
      cvPresent: true,
      cvScanStatus: "CLEAN",
      interviewStatus: "SCHEDULED",
    });
    expect(
      adaptApplicationListItem({
        ...payload,
        maskedEmail: undefined,
        applicantEmail: "applicant@example.invalid",
        maskedPhone: undefined,
        applicantPhone: "+966500001234",
      }).maskedEmail,
    ).toBe("a***@example.invalid");
    expect(() =>
      adaptApplicationListItem({ ...payload, status: "INVENTED" }),
    ).toThrow();
    expect(() =>
      adaptApplicationListItem({ ...payload, cvFileId: id }),
    ).toThrow(/CV or cover letter/u);
  });

  it("accepts canonical PostgreSQL UUIDs outside RFC versions 1-5", () => {
    const deterministicJobPostId = "66aa1039-a029-7f15-773e-2476a6aa3ba1";

    expect(
      adaptApplicationListItem({
        ...payload,
        jobPostId: deterministicJobPostId,
      }).jobPostId,
    ).toBe(deterministicJobPostId);
    expect(() =>
      adaptApplicationListItem({ ...payload, jobPostId: "not-a-uuid" }),
    ).toThrow(/jobPostId/u);
  });

  it("adapts bounded zero-based pages and stable totals", () => {
    const page = adaptApplicationQueuePage({
      content: [payload],
      page: 1,
      size: 20,
      totalElements: 21,
      totalPages: 2,
      hasNext: false,
      hasPrevious: true,
    });
    expect(page.applications).toHaveLength(1);
    expect(page.page).toBe(1);
    expect(page.size).toBe(20);
    expect(page.totalElements).toBe(21);
    expect(page.hasNext).toBe(false);
    expect(page.hasPrevious).toBe(true);
    expect(() =>
      adaptApplicationQueuePage({
        content: [payload],
        page: 0,
        size: 101,
        totalElements: 1,
        totalPages: 1,
      }),
    ).toThrow(/page size/u);
  });

  it("uses only the exact application-read guard", () => {
    expect(
      applicationsAccess(new Set([Permission.RecruitmentApplicationRead])),
    ).toEqual({ mayLoad: true });
    expect(applicationsAccess(new Set([Permission.RecruitmentManage]))).toEqual(
      {
        mayLoad: false,
      },
    );
  });

  it("keys filters and pagination by every scope dimension", () => {
    expect(
      applicationsQueryKey(scope, {
        ...defaultApplicationFilters,
        jobPostId: jobId,
        status: "SHORTLISTED",
        hasCv: true,
        cvScanStatus: "CLEAN",
        hasInterview: true,
        interviewStatus: "SCHEDULED",
        page: 1,
        size: 20,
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
      true,
      "CLEAN",
      true,
      "SCHEDULED",
      1,
      20,
    ]);
    expect(
      applicationsQueryKey(
        { ...scope, company: { id: "other-company", label: "Other" } },
        defaultApplicationFilters,
      )[2],
    ).toBe("other-company");
  });

  it("records contract, privacy and display boundaries", () => {
    expect(applicationsContract).toMatchObject({
      serverJobFilter: true,
      serverStatusFilter: true,
      serverCvFilter: true,
      serverInterviewFilter: true,
      serverPagination: true,
      serverSort: true,
      cvIndicator: true,
      contactsReturnedByBackend: "masked",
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
    expect(
      applicationFiltersAreActive({
        ...defaultApplicationFilters,
        status: "INTERVIEW",
      }),
    ).toBe(true);
    expect(applicationFiltersAreActive(defaultApplicationFilters)).toBe(false);
  });

  it("renders privacy-minimal bilingual cards, CV/interview indicators, and Riyadh time", () => {
    const application = adaptApplicationListItem(payload);
    const { rerender } = render(
      <MemoryRouter>
        <ApplicationsListPage
          locale="en"
          scope={scope}
          canOpenDetail
          state={{
            kind: "success",
            page: {
              applications: [application],
              page: 0,
              size: 20,
              totalElements: 1,
              totalPages: 1,
              hasNext: false,
              hasPrevious: false,
            },
          }}
        />
      </MemoryRouter>,
    );
    expect(screen.getByRole("heading", { name: "Applications" })).toBeVisible();
    expect(screen.getByText("a***@example.invalid").tagName).toBe("BDI");
    expect(screen.getByText("********1234").tagName).toBe("BDI");
    expect(screen.getByText("CLEAN")).toBeVisible();
    expect(screen.getByText("SCHEDULED")).toBeVisible();
    expect(screen.queryByText("applicant@example.invalid")).toBeNull();
    expect(screen.getByRole("link", { name: "View detail" })).toHaveAttribute(
      "href",
      `/recruitment/applications/${id}`,
    );
    expect(
      screen.queryByRole("heading", { name: "Activation status" }),
    ).not.toBeInTheDocument();
    rerender(
      <MemoryRouter>
        <ApplicationsListPage locale="ar" scope={scope} />
      </MemoryRouter>,
    );
    expect(
      screen.getByRole("heading", { name: "طلبات التوظيف" }),
    ).toBeVisible();
  });

  it("withholds sensitive detail navigation without the exact permissioned route", () => {
    const application = adaptApplicationListItem(payload);
    render(
      <MemoryRouter>
        <ApplicationsListPage
          locale="en"
          scope={scope}
          canOpenDetail={false}
          state={{
            kind: "success",
            page: {
              applications: [application],
              page: 0,
              size: 20,
              totalElements: 1,
              totalPages: 1,
              hasNext: false,
              hasPrevious: false,
            },
          }}
        />
      </MemoryRouter>,
    );
    expect(screen.queryByRole("link", { name: "View detail" })).toBeNull();
    expect(screen.getByText("Detail is unavailable")).toBeVisible();
  });

  it("exposes job, status, CV, interview filters and pagination controls", async () => {
    const user = userEvent.setup();
    const onFiltersChange = vi.fn();
    render(
      <MemoryRouter>
        <ApplicationsListPage
          locale="en"
          scope={scope}
          filters={{
            ...defaultApplicationFilters,
            page: 0,
          }}
          onFiltersChange={onFiltersChange}
          state={{
            kind: "success",
            page: {
              applications: [adaptApplicationListItem(payload)],
              page: 0,
              size: 20,
              totalElements: 40,
              totalPages: 2,
              hasNext: true,
              hasPrevious: false,
            },
          }}
        />
      </MemoryRouter>,
    );
    expect(
      screen.queryByRole("group", { name: "Application filters" }),
    ).not.toBeInTheDocument();
    const filterToggle = screen.getByRole("button", { name: "Show filters" });
    expect(filterToggle).toHaveAttribute("aria-expanded", "false");
    await user.click(filterToggle);
    expect(filterToggle).toHaveAttribute("aria-expanded", "true");
    expect(screen.getByLabelText("Job identifier")).toBeVisible();
    expect(screen.getByLabelText("Status")).toBeVisible();
    expect(screen.getByLabelText("CV")).toBeVisible();
    expect(screen.getByLabelText("CV scan")).toBeVisible();
    expect(screen.getByLabelText("Interview")).toBeVisible();
    expect(screen.getByLabelText("Interview status")).toBeVisible();
    await user.selectOptions(screen.getByLabelText("Status"), "INTERVIEW");
    expect(onFiltersChange).toHaveBeenCalledWith(
      expect.objectContaining({ status: "INTERVIEW", page: 0 }),
    );
    const hideToggle = screen.getByRole("button", { name: "Hide filters" });
    await user.click(hideToggle);
    expect(hideToggle).toHaveAttribute("aria-expanded", "false");
    expect(
      screen.queryByRole("group", { name: "Application filters" }),
    ).not.toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: "Next" }));
    expect(onFiltersChange).toHaveBeenCalledWith(
      expect.objectContaining({ page: 1 }),
    );
    expect(screen.getByRole("button", { name: "Previous" })).toBeDisabled();
    expect(screen.getByText(/Page 1 of 2/u)).toBeVisible();
  });

  it("presents the filter surface and clears active filters as one action", async () => {
    const user = userEvent.setup();
    const onFiltersChange = vi.fn();
    render(
      <MemoryRouter>
        <ApplicationsListPage
          locale="en"
          scope={scope}
          filters={{ ...defaultApplicationFilters, status: "INTERVIEW" }}
          onFiltersChange={onFiltersChange}
          state={{ kind: "empty" }}
        />
      </MemoryRouter>,
    );

    expect(
      screen.getByRole("group", { name: "Application filters" }),
    ).toBeVisible();
    expect(
      screen.getByRole("button", { name: "Hide filters" }),
    ).toHaveAttribute("aria-expanded", "true");
    expect(
      screen.getByRole("heading", { name: "Filter applicants" }),
    ).toBeVisible();
    expect(screen.getByText("1", { selector: "strong" })).toBeVisible();
    await user.click(screen.getByRole("button", { name: "Clear filters" }));
    expect(onFiltersChange).toHaveBeenCalledWith(defaultApplicationFilters);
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
