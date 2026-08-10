import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { PublicContentPage } from "./ContentPage";
import { ContentEditorFoundation } from "./ContentEditorFoundation";
import {
  adaptContentPage,
  contentAccess,
  contentDisplayPolicy,
  cmsSections,
  contentContractCapabilities,
  contactMessageQueuePolicy,
  contactMessagesQueryKey,
  adaptContactMessageForTriage,
  contentPreviewPolicy,
  contentPrivacyPolicy,
  contentQueryKey,
  requirePublishConfirmation,
  validateBilingualContentDraft,
} from "./model";
const id = "00000000-0000-4000-8000-000000000001";
const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;
describe("Public Content foundation", () => {
  it("adapts backend pages without persistence entities", () => {
    expect(
      adaptContentPage({
        id,
        slug: "about",
        titleEn: "About",
        titleAr: "من نحن",
        pageType: "ABOUT",
        status: "DRAFT",
        publishedAt: null,
      }),
    ).toMatchObject({ id, pageType: "ABOUT", status: "DRAFT" });
  });
  it("separates all three permissions", () => {
    expect(contentAccess(new Set(["content.manage", "file.manage"]))).toEqual({
      mayManage: true,
      mayReadContactMessages: false,
      mayManageFiles: true,
    });
  });
  it("keys all scope dimensions", () => {
    expect(contentQueryKey(scope)).toEqual([
      "content",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
    ]);
  });
  it("renders bilingual fail-closed pages", () => {
    const { rerender } = render(
      <PublicContentPage locale="en" scope={scope} />,
    );
    expect(
      screen.getByRole("heading", { name: "Public Content Editor" }),
    ).toBeVisible();
    rerender(<PublicContentPage locale="ar" scope={scope} />);
    expect(
      screen.getByRole("heading", { name: "محرر المحتوى العام" }),
    ).toBeVisible();
  });

  it("defines privacy and display policy", () => {
    expect(contentPrivacyPolicy).toEqual({
      persistentCacheAllowed: false,
      draftsAllowedInUrlsLogsOrAnalytics: false,
      contactMessagesAllowedInPersistentCache: false,
      signedUrlsAllowedInPersistenceOrLogs: false,
      fixturesMayContainRealData: false,
      clearOnLogoutOrScopeChange: true,
    });
    expect(contentDisplayPolicy).toEqual({
      timeZone: "Asia/Riyadh",
      bidiIsolation: true,
      currency: "not-applicable-no-money-field",
    });
  });

  it.each([
    ["loading", "Loading content", "status", "true"],
    ["empty", "No content", "status", null],
    ["filtered-empty", "No matching content", "status", null],
    ["permission-limited", "Content access is unavailable", "status", null],
    ["validation", "Content validation failed", "alert", null],
    ["conflict", "Content changed on the server", "alert", null],
    ["rate-limited", "Too many requests", "alert", null],
    ["integration-error", "Content service is unavailable", "alert", null],
    ["offline", "You are offline", "alert", null],
    ["disabled", "Content editor is unavailable", "status", null],
    ["submitting", "Saving content", "status", "true"],
    ["not-found", "Page unavailable", "alert", null],
  ] as const)("renders the %s state", (kind, text, role, busy) => {
    render(<PublicContentPage locale="en" scope={scope} state={{ kind }} />);
    const region = screen.getByRole(role);
    expect(region).toHaveTextContent(text);
    if (busy) expect(region).toHaveAttribute("aria-busy", busy);
  });

  it("renders backend values with bidi and Riyadh time", () => {
    const page = adaptContentPage({
      id,
      slug: "privacy-policy-v2",
      titleEn: "Privacy",
      titleAr: "الخصوصية",
      pageType: "PRIVACY_POLICY",
      status: "PUBLISHED",
      publishedAt: "2026-07-30T10:00:00Z",
    });
    const { container } = render(
      <PublicContentPage
        locale="ar"
        scope={scope}
        state={{ kind: "success", pages: [page] }}
      />,
    );
    expect(screen.getByText("privacy-policy-v2").tagName).toBe("BDI");
    expect(container.querySelector("time")).toHaveAttribute(
      "datetime",
      "2026-07-30T10:00:00Z",
    );
  });

  it("defines the complete CMS information architecture", () => {
    expect(cmsSections).toEqual([
      "pages",
      "blocks",
      "banners",
      "faqs",
      "legal-documents",
      "contact-messages",
      "files",
    ]);
  });

  it("validates bilingual content and requires publish confirmation", () => {
    expect(
      validateBilingualContentDraft({
        titleEn: "",
        titleAr: "عنوان",
        bodyEn: "Body",
        bodyAr: "",
        versionNote: "",
      }),
    ).toEqual(["titleEn", "bodyAr"]);
    expect(requirePublishConfirmation(id, false)).toBe(false);
    expect(requirePublishConfirmation(id, true)).toBe(true);
  });

  it("fails closed for preview, reorder, unpublish, and audit result", () => {
    expect(contentContractCapabilities).toMatchObject({
      reorder: false,
      protectedPreview: false,
      unpublish: false,
      versionNote: false,
      publicationAuditResult: false,
    });
    expect(contentPreviewPolicy).toEqual({
      anonymousDraftPreviewAllowed: false,
      protectedPreviewAvailable: false,
      publicEndpointsMayReturnPublishedOnly: true,
    });
  });

  it("renders bilingual editor and asset foundations without publication actions", () => {
    const { container } = render(
      <ContentEditorFoundation
        draft={{
          titleEn: "Title",
          titleAr: "عنوان",
          bodyEn: "Body",
          bodyAr: "المحتوى",
          versionNote: "",
        }}
        onAsset={() => undefined}
        onBodyAr={() => undefined}
        onBodyEn={() => undefined}
        onTitleAr={() => undefined}
        onTitleEn={() => undefined}
      />,
    );
    expect(container.querySelector('[dir="rtl"]')).toBeInTheDocument();
    expect(container.querySelector('[dir="ltr"]')).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /publish/i })).toBeNull();
    expect(screen.getByText(/local text summary/i)).toBeVisible();
  });

  it("maps contact messages to a separate privacy-minimal triage item", () => {
    const item = adaptContactMessageForTriage({
      id,
      senderName: "Real Name",
      senderPhone: "+966500000000",
      senderEmail: "private@example.test",
      subject: "Private subject",
      messageBody: "Private body",
      sourcePage: "contact",
      sourceApp: "spa",
      status: "NEW",
      submittedAt: "2026-07-30T10:00:00Z",
      createdAt: "2026-07-30T10:00:00Z",
    });
    expect(item).toEqual({
      id,
      sourcePage: "contact",
      sourceApp: "spa",
      status: "NEW",
      submittedAt: "2026-07-30T10:00:00Z",
    });
    expect(JSON.stringify(item)).not.toContain("private");
    expect(contactMessagesQueryKey(scope)).toEqual([
      "content",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
      "contact-messages",
    ]);
    expect(contactMessageQueuePolicy).toMatchObject({
      readOnly: true,
      persistentCacheAllowed: false,
      senderDataShownInQueue: false,
      messageBodyShownInQueue: false,
    });
  });
});
