import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { useState } from "react";
import { describe, expect, it, vi } from "vitest";
import { HiringPostEditorPage } from "./HiringPostEditorPage";
import { HiringPostListPage } from "./HiringPostListPage";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  adaptHiringPost,
  adaptHiringPostList,
  adaptJobQuestions,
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

  it("adapts the paginated management list returned by the live backend", () => {
    expect(
      adaptHiringPostList({
        content: [payload],
        page: 0,
        size: 20,
        totalElements: 1,
        totalPages: 1,
      }),
    ).toHaveLength(1);
  });

  it("adapts the paginated question list returned during backend rollout", () => {
    expect(
      adaptJobQuestions({
        content: [
          {
            id: "00000000-0000-4000-8000-000000000010",
            jobPostId: id,
            promptEn: "Why Ikal?",
            promptAr: "لماذا إكال؟",
            responseType: "LONG_TEXT",
            required: true,
            options: [],
            sortOrder: 0,
            version: 0,
          },
        ],
      }),
    ).toHaveLength(1);
  });

  it("does not misreport a request failure as an empty job list", () => {
    render(
      <HiringPostListPage locale="en" jobs={[]} loading={false} loadFailed />,
      { wrapper: MemoryRouter },
    );

    expect(screen.getByRole("alert")).toHaveTextContent(
      "Job posts could not be loaded",
    );
    expect(screen.queryByText("No jobs found")).not.toBeInTheDocument();
  });

  it("renders job posts as spacious Material cards with accessible actions", () => {
    const job = adaptHiringPost(payload);
    render(
      <HiringPostListPage
        locale="en"
        jobs={[job]}
        loading={false}
        scope={{
          ...scope,
          company: {
            id,
            label: "Ikal Foods",
            labels: { en: "Ikal Foods", ar: "أغذية إيكال" },
          },
        }}
      />,
      { wrapper: MemoryRouter },
    );

    expect(screen.getByRole("heading", { name: "Job posts" })).toBeVisible();
    expect(screen.getByRole("heading", { name: "Test role" })).toBeVisible();
    expect(screen.getByText("Ikal Foods")).toBeVisible();
    expect(screen.queryByText(id)).not.toBeInTheDocument();
    expect(
      screen.getByRole("searchbox").closest("label")?.querySelector("svg"),
    ).toBeInTheDocument();
    expect(
      screen
        .getAllByText("Published")
        .find((element) => element.hasAttribute("data-status")),
    ).toHaveAttribute("data-status", "PUBLISHED");
    expect(screen.getByRole("link", { name: /Create job/u })).toHaveClass(
      "hiring-job-list__create-action",
    );
    expect(screen.getByRole("link", { name: /Open post/u })).toHaveAttribute(
      "href",
      `/recruitment/jobs/${id}/edit`,
    );
  });

  it("allows a new post to select its brand and job type and stage questions", () => {
    const onSave = vi.fn().mockResolvedValue(undefined);
    const onCreateQuestion = vi.fn();
    render(
      <HiringPostEditorPage
        brandOptions={[
          {
            id: "00000000-0000-4000-8000-000000000002",
            name: { en: "Ikal Coffee", ar: "إيكال كوفي" },
            status: "ACTIVE",
          },
        ]}
        jobId="new"
        locale="en"
        onCreateQuestion={onCreateQuestion}
        onSave={onSave}
        scope={scope}
        state={{
          kind: "success",
          job: adaptHiringPost(payload),
          canSave: true,
        }}
      />,
      { wrapper: MemoryRouter },
    );

    fireEvent.change(screen.getByLabelText("Brand"), {
      target: { value: "00000000-0000-4000-8000-000000000002" },
    });
    fireEvent.change(screen.getByLabelText("Job type"), {
      target: { value: "PART_TIME" },
    });
    fireEvent.change(screen.getByLabelText("Arabic prompt"), {
      target: { value: "هل لديك خبرة؟" },
    });
    fireEvent.change(screen.getByLabelText("English prompt"), {
      target: { value: "Do you have experience?" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Add question" }));

    expect(onCreateQuestion).toHaveBeenCalledWith(
      expect.objectContaining({
        promptAr: "هل لديك خبرة؟",
        promptEn: "Do you have experience?",
        responseType: "LONG_TEXT",
      }),
    );

    fireEvent.click(screen.getByRole("button", { name: "Save content" }));
    expect(onSave).toHaveBeenCalledWith(
      expect.objectContaining({
        brandId: "00000000-0000-4000-8000-000000000002",
        jobType: "PART_TIME",
      }),
    );
  });

  it("preserves entered bilingual content while a new job with a staged question is saving", async () => {
    const saveContent = vi.fn();

    function NewJobHarness() {
      const [saving, setSaving] = useState(false);
      const [questions, setQuestions] = useState<
        Parameters<typeof HiringPostEditorPage>[0]["questions"]
      >([]);

      return (
        <HiringPostEditorPage
          jobId="new"
          locale="en"
          onCreateQuestion={(question) => {
            setQuestions([
              {
                ...question,
                id: "draft-question",
                jobPostId: "new",
                sortOrder: 0,
                version: 0,
              },
            ]);
          }}
          onSave={(input) => {
            saveContent(input);
            setSaving(true);
            return new Promise<void>(() => undefined);
          }}
          questions={questions}
          saving={saving}
          scope={scope}
          state={{
            kind: "success",
            job: adaptHiringPost(payload),
            canSave: true,
          }}
        />
      );
    }

    render(<NewJobHarness />, { wrapper: MemoryRouter });

    fireEvent.change(screen.getByLabelText("English title"), {
      target: { value: "Guest experience lead" },
    });
    fireEvent.change(screen.getByLabelText("العنوان بالعربية"), {
      target: { value: "قائد تجربة الضيوف" },
    });
    fireEvent.change(screen.getByLabelText("English description"), {
      target: { value: "Lead the complete guest journey." },
    });
    fireEvent.change(screen.getByLabelText("الوصف بالعربية"), {
      target: { value: "قيادة رحلة الضيف الكاملة." },
    });
    fireEvent.change(screen.getByLabelText("English prompt"), {
      target: { value: "Why do you want this role?" },
    });
    fireEvent.change(screen.getByLabelText("Arabic prompt"), {
      target: { value: "لماذا ترغب في هذه الوظيفة؟" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Add question" }));
    await waitFor(() => {
      expect(screen.getByText("Why do you want this role?")).toBeVisible();
    });
    fireEvent.click(screen.getByRole("button", { name: "Save content" }));

    expect(screen.getByLabelText("English title")).toHaveValue(
      "Guest experience lead",
    );
    expect(screen.getByLabelText("العنوان بالعربية")).toHaveValue(
      "قائد تجربة الضيوف",
    );
    expect(screen.getByLabelText("English description")).toHaveValue(
      "Lead the complete guest journey.",
    );
    expect(screen.getByLabelText("الوصف بالعربية")).toHaveValue(
      "قيادة رحلة الضيف الكاملة.",
    );
    expect(saveContent).toHaveBeenCalledWith(
      expect.objectContaining({
        titleEn: "Guest experience lead",
        titleAr: "قائد تجربة الضيوف",
        descriptionEn: "Lead the complete guest journey.",
        descriptionAr: "قيادة رحلة الضيف الكاملة.",
      }),
    );
    expect(
      screen.getByRole("button", { name: "Saving hiring post" }),
    ).toBeDisabled();
  });

  it("edits the complete bilingual question without overwriting either language", async () => {
    const question = adaptJobQuestions([
      {
        id: "00000000-0000-4000-8000-000000000010",
        jobPostId: id,
        promptEn: "Old English prompt",
        promptAr: "السؤال العربي القديم",
        responseType: "LONG_TEXT",
        required: false,
        options: [],
        sortOrder: 0,
        version: 2,
      },
    ])[0];
    const onUpdateQuestion = vi.fn().mockResolvedValue(undefined);
    render(
      <HiringPostEditorPage
        jobId={id}
        locale="en"
        onUpdateQuestion={onUpdateQuestion}
        questions={question ? [question] : []}
        scope={scope}
        state={{
          kind: "success",
          job: adaptHiringPost(payload),
          canSave: true,
        }}
      />,
      { wrapper: MemoryRouter },
    );

    fireEvent.click(screen.getByRole("button", { name: "Edit" }));
    fireEvent.change(screen.getByLabelText("Arabic prompt"), {
      target: { value: "السؤال العربي الجديد" },
    });
    fireEvent.change(screen.getByLabelText("English prompt"), {
      target: { value: "New English prompt" },
    });
    fireEvent.change(screen.getByLabelText("Response type"), {
      target: { value: "SINGLE_CHOICE" },
    });
    fireEvent.change(screen.getByLabelText("Options, one per line"), {
      target: { value: "Yes\nNo" },
    });
    fireEvent.click(screen.getByLabelText("Required"));
    fireEvent.click(screen.getByRole("button", { name: "Save question" }));

    await waitFor(() => {
      expect(onUpdateQuestion).toHaveBeenCalledWith(
        expect.objectContaining({
          promptAr: "السؤال العربي الجديد",
          promptEn: "New English prompt",
          responseType: "SINGLE_CHOICE",
          required: true,
          options: ["Yes", "No"],
          version: 2,
        }),
      );
    });
  });

  it("keeps invalid choice questions in the form and explains the problem", () => {
    const onCreateQuestion = vi.fn();
    render(
      <HiringPostEditorPage
        jobId="new"
        locale="en"
        onCreateQuestion={onCreateQuestion}
        scope={scope}
        state={{
          kind: "success",
          job: adaptHiringPost(payload),
          canSave: true,
        }}
      />,
      { wrapper: MemoryRouter },
    );

    fireEvent.change(screen.getByLabelText("Arabic prompt"), {
      target: { value: "أي وردية؟" },
    });
    fireEvent.change(screen.getByLabelText("English prompt"), {
      target: { value: "Which shift?" },
    });
    fireEvent.change(screen.getByLabelText("Response type"), {
      target: { value: "SINGLE_CHOICE" },
    });
    fireEvent.change(screen.getByLabelText("Options, one per line"), {
      target: { value: "Morning" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Add question" }));

    expect(screen.getByRole("alert")).toHaveTextContent(
      "Add at least two distinct options",
    );
    expect(onCreateQuestion).not.toHaveBeenCalled();
    expect(screen.getByLabelText("English prompt")).toHaveValue("Which shift?");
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
    expect(
      screen.queryByRole("heading", { name: "Activation status" }),
    ).not.toBeInTheDocument();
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
