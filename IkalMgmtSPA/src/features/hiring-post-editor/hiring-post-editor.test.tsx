import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it } from "vitest";
import { HiringPostEditorPage } from "./HiringPostEditorPage";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  adaptHiringPost,
  hiringPostAccess,
  hiringPostContract,
  hiringPostDisplayPolicy,
  hiringPostPrivacyPolicy,
  hiringPostQueryKey,
} from "./model";

const id = "00000000-0000-4000-8000-000000000001";
const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;
const payload = {
  id,
  ikalCompanyId: id,
  titleEn: "Test role",
  titleAr: "وظيفة اختبار",
  descriptionEn: "English description",
  descriptionAr: "الوصف العربي",
  requirementsEn: "English requirements",
  requirementsAr: "المتطلبات العربية",
  jobType: "FULL_TIME",
  status: "PUBLISHED",
  publishedAt: "2026-07-30T12:00:00Z",
  closedAt: null,
};

describe("Hiring Post Editor foundation", () => {
  it("strictly adapts the verified management projection", () => {
    expect(adaptHiringPost(payload)).toMatchObject({
      id,
      companyId: id,
      title: { en: "Test role", ar: "وظيفة اختبار" },
      jobType: "FULL_TIME",
      status: "PUBLISHED",
      publishedAt: "2026-07-30T12:00:00Z",
      closedAt: null,
    });
    expect(() => adaptHiringPost({ ...payload, status: "INVENTED" })).toThrow();
    expect(() =>
      adaptHiringPost({ ...payload, publishedAt: "2026-07-30" }),
    ).toThrow();
  });

  it("uses the exact recruitment.job.manage guard for read and save", () => {
    expect(
      hiringPostAccess(new Set([Permission.RecruitmentJobManage])),
    ).toEqual({
      mayLoad: true,
      maySave: true,
    });
    expect(hiringPostAccess(new Set())).toEqual({
      mayLoad: false,
      maySave: false,
    });
  });

  it("keys the job by every scope dimension and route identifier", () => {
    expect(hiringPostQueryKey(scope, id)).toEqual([
      "recruitment",
      "hiring-post-editor",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
      id,
    ]);
  });

  it("records backend and privacy/display boundaries", () => {
    expect(hiringPostContract).toMatchObject({
      dedicatedDetail: true,
      bilingualContent: true,
      location: true,
      publishAction: true,
      applicantCount: false,
    });
    expect(hiringPostPrivacyPolicy).toEqual({
      persistentCacheAllowed: false,
      payloadsAllowedInUrlsLogsOrAnalytics: false,
      screenshotsMayContainRealApplicantOrJobData: false,
      realDataInFixtures: false,
      clearOnLogoutOrScopeChange: true,
    });
    expect(hiringPostDisplayPolicy).toMatchObject({
      bidiIsolation: true,
      timeZone: "Asia/Riyadh",
      currency: "not-applicable-no-money-field",
    });
  });

  it("renders bilingual fields, isolated identifiers, and Riyadh instants", () => {
    const job = adaptHiringPost(payload);
    const preview = {
      id,
      title: "Test role",
      description: "English description",
      requirements: "English requirements",
      jobType: "FULL_TIME" as const,
      questions: [],
    };
    const { rerender } = render(
      <HiringPostEditorPage
        jobId={id}
        locale="en"
        scope={scope}
        state={{ kind: "success", job, canSave: true }}
        preview={preview}
      />,
      { wrapper: MemoryRouter },
    );
    expect(
      screen.getByRole("heading", { name: "Edit hiring post" }),
    ).toBeVisible();
    expect(screen.getByLabelText("English title")).toHaveValue("Test role");
    expect(screen.getByLabelText("العنوان بالعربية")).toHaveAttribute(
      "dir",
      "rtl",
    );
    expect(
      screen
        .getAllByText("Full-time")
        .some((element) => element.tagName === "BDI"),
    ).toBe(true);
    expect(screen.getByText(id).tagName).toBe("BDI");
    expect(
      screen.getByRole("heading", {
        name: "Management preview — not public",
      }),
    ).toBeVisible();
    rerender(
      <HiringPostEditorPage
        jobId={id}
        locale="ar"
        scope={scope}
        state={{ kind: "success", job, canSave: true }}
        preview={preview}
      />,
    );
    expect(
      screen.getByRole("heading", { name: "تعديل إعلان وظيفي" }),
    ).toBeVisible();
    expect(
      screen
        .getAllByText("دوام كامل")
        .some((element) => element.tagName === "BDI"),
    ).toBe(true);
  });

  it.each([
    ["loading", "Loading hiring post", "status", "true"],
    ["empty", "No hiring post", "status", null],
    ["filtered-empty", "No matching hiring post", "status", null],
    ["permission-limited", "Hiring-post access is unavailable", "status", null],
    ["validation", "Hiring-post validation failed", "alert", null],
    ["conflict", "Hiring post changed on the server", "alert", null],
    ["rate-limited", "Too many requests", "alert", null],
    ["integration-error", "Recruitment service is unavailable", "alert", null],
    ["offline", "You are offline", "alert", null],
    ["disabled", "Hiring Post Editor is unavailable", "status", null],
    ["submitting", "Saving hiring post", "status", "true"],
    ["not-found", "Page unavailable", "alert", null],
  ] as const)("renders the %s state accessibly", (kind, text, role, busy) => {
    render(
      <HiringPostEditorPage
        jobId={id}
        locale="en"
        scope={scope}
        state={{ kind }}
      />,
      { wrapper: MemoryRouter },
    );
    const region = screen.getByRole(role);
    expect(region).toHaveTextContent(text);
    if (busy) expect(region).toHaveAttribute("aria-busy", busy);
  });
});
