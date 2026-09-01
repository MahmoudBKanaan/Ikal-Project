import { render, screen, waitFor } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import type { ReactElement } from "react";
import { describe, expect, it } from "vitest";
import { PublicContentPage } from "./ContentPage";
import { ContentEditorFoundation } from "./ContentEditorFoundation";
import { HeroCarouselManager } from "./HeroCarouselManager";
import { Permission } from "@shared/permissions/permission-catalogue";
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
  adaptHeroImage,
  adaptBanner,
  adaptFaq,
  adaptLegalDocument,
  adaptContactMessageDetail,
  adaptContentPageDetail,
  heroCarouselCanAdd,
  heroCarouselCanRemove,
  heroPublicCachePolicy,
  legalDocumentIsMutable,
  validateHeroImageDimensions,
  validateHeroImageFile,
} from "./model";
import { generatedOperation } from "@shared/api/adapters/generated-operations";

function renderContent(ui: ReactElement) {
  return render(<MemoryRouter>{ui}</MemoryRouter>);
}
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
  it("adapts managed hero images and enforces the current image ratio", () => {
    expect(
      adaptHeroImage({
        id,
        brandId: "00000000-0000-0000-0000-000000000104",
        fileAssetId: null,
        imageUrl: "/catalog/v1/luqma/heroes/01.webp",
        altTextEn: "Offer",
        altTextAr: "عرض",
        sortOrder: 0,
        pixelWidth: 4970,
        pixelHeight: 2297,
      }),
    ).toMatchObject({ sortOrder: 0, pixelWidth: 4970, pixelHeight: 2297 });
    expect(validateHeroImageDimensions(4970, 2297)).toBe(true);
    expect(validateHeroImageDimensions(2000, 1000)).toBe(false);
    expect(validateHeroImageDimensions(1000, 2000)).toBe(false);
  });
  it("separates management, preview, publication, legal, contact, and file permissions", () => {
    expect(
      contentAccess(new Set([Permission.ContentManage, Permission.FileManage])),
    ).toEqual({
      mayRead: true,
      mayManage: true,
      mayPreview: false,
      mayPublish: false,
      mayPublishLegal: false,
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
    const { rerender } = renderContent(
      <PublicContentPage locale="en" scope={scope} />,
    );
    expect(screen.getByRole("heading", { name: "Ikal Content" })).toBeVisible();
    rerender(
      <MemoryRouter>
        <PublicContentPage locale="ar" scope={scope} />
      </MemoryRouter>,
    );
    expect(screen.getByRole("heading", { name: "محتوى إيكال" })).toBeVisible();
  });

  it("keeps Ikal publishing and Luqma app content in separate workspaces", async () => {
    const { unmount } = renderContent(
      <PublicContentPage canManage locale="en" scope={scope} />,
    );
    expect(screen.getByRole("heading", { name: "Ikal Content" })).toBeVisible();
    expect(screen.queryByRole("link", { name: "Hero carousel" })).toBeNull();
    unmount();

    renderContent(
      <HeroCarouselManager
        brandId={null}
        brandLookupState="unavailable"
        canManage={false}
        canManageFiles={false}
        locale="en"
      />,
    );
    expect(
      screen.getByRole("heading", { name: "Luqma Content" }),
    ).toBeVisible();
    expect(screen.getByRole("link", { name: "Ikal Content" })).toHaveAttribute(
      "href",
      "/content/ikal",
    );
    await waitFor(() => {
      expect(screen.getByText(/The Luqma brand is unavailable/u)).toBeVisible();
    });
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
    renderContent(
      <PublicContentPage locale="en" scope={scope} state={{ kind }} />,
    );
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
    const { container } = renderContent(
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

  it("activates server-backed preview, reorder, and unpublish capabilities", () => {
    expect(contentContractCapabilities).toMatchObject({
      reorder: true,
      protectedPreview: true,
      unpublish: true,
      versionNote: false,
      publicationAuditResult: false,
    });
    expect(contentPreviewPolicy).toEqual({
      anonymousDraftPreviewAllowed: false,
      protectedPreviewAvailable: true,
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
    expect(screen.getByText(/sanitized by the server/i)).toBeVisible();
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

  it("keeps contact-message PII on the on-demand detail projection only", () => {
    const detail = adaptContactMessageDetail({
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
      resolvedBy: null,
      resolvedAt: null,
      resolutionNote: null,
    });
    expect(detail.senderEmail).toBe("private@example.test");
    expect(detail.messageBody).toBe("Private body");
  });

  it("adapts page detail, banners, FAQs, and immutable legal versions", () => {
    const page = adaptContentPage({
      id,
      slug: "about",
      titleEn: "About",
      titleAr: "من نحن",
      pageType: "ABOUT",
      status: "DRAFT",
      publishedAt: null,
      version: 2,
    });
    expect(page.version).toBe(2);
    expect(
      adaptContentPageDetail({
        page,
        blocks: [
          {
            id: "00000000-0000-4000-8000-000000000002",
            pageId: id,
            blockKey: "body",
            contentEn: "<p>Hello</p>",
            contentAr: "<p>مرحبا</p>",
            type: "RICH_TEXT",
            sortOrder: 0,
            status: "ACTIVE",
            version: 1,
          },
        ],
      }).blocks,
    ).toHaveLength(1);
    expect(
      adaptBanner({
        id,
        brandId: "00000000-0000-4000-8000-000000000104",
        titleEn: "Offer",
        titleAr: "عرض",
        imageFileId: "00000000-0000-4000-8000-000000000010",
        targetUrl: null,
        status: "ACTIVE",
        version: 0,
      }).titleEn,
    ).toBe("Offer");
    expect(
      adaptFaq({
        id,
        questionEn: "Hours?",
        questionAr: "الساعات؟",
        answerEn: "Open",
        answerAr: "مفتوح",
        sortOrder: 0,
        status: "INACTIVE",
        version: 0,
      }).status,
    ).toBe("INACTIVE");
    const published = adaptLegalDocument({
      id,
      type: "PRIVACY_POLICY",
      version: "1.0",
      titleEn: "Privacy",
      titleAr: "الخصوصية",
      bodyEn: "<p>Body</p>",
      bodyAr: "<p>المحتوى</p>",
      status: "PUBLISHED",
      publishedAt: "2026-07-30T10:00:00Z",
      lockVersion: 3,
    });
    expect(legalDocumentIsMutable(published)).toBe(false);
    expect(published.lockVersion).toBe(3);
  });

  it("enforces hero carousel limits, MIME, size, and generated operations", () => {
    expect(heroCarouselCanAdd(9)).toBe(true);
    expect(heroCarouselCanAdd(10)).toBe(false);
    expect(heroCarouselCanRemove(1)).toBe(false);
    expect(heroCarouselCanRemove(2)).toBe(true);
    expect(validateHeroImageFile({ type: "image/gif", size: 100 })).toMatch(
      /PNG, JPEG, or WebP/,
    );
    expect(
      validateHeroImageFile({ type: "image/png", size: 11 * 1024 * 1024 }),
    ).toMatch(/10 MB/);
    expect(
      validateHeroImageFile({ type: "image/webp", size: 1024 }),
    ).toBeNull();
    expect(heroPublicCachePolicy).toEqual({
      maxAgeSeconds: 30,
      mustRevalidate: true,
      persistence: "forbidden",
    });
    expect(generatedOperation("list_3").method).toBe("GET");
    expect(generatedOperation("create_5").method).toBe("POST");
    expect(generatedOperation("reorder").method).toBe("PUT");
    expect(generatedOperation("previewContentPage").method).toBe("POST");
    expect(generatedOperation("unpublishContentPage").method).toBe("POST");
  });

  it("hides publish on the hub when the operator cannot publish", () => {
    const page = adaptContentPage({
      id,
      slug: "about",
      titleEn: "About",
      titleAr: "من نحن",
      pageType: "ABOUT",
      status: "DRAFT",
      publishedAt: null,
      version: 1,
    });
    renderContent(
      <PublicContentPage
        canManage
        locale="en"
        scope={scope}
        state={{ kind: "success", pages: [page] }}
      />,
    );
    expect(screen.queryByRole("button", { name: "Publish" })).toBeNull();
    expect(screen.getByRole("link", { name: "Edit" })).toHaveAttribute(
      "href",
      `/content/ikal/pages/${id}/edit`,
    );
  });
});
