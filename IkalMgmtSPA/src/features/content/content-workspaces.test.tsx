import {
  fireEvent,
  render,
  screen,
  waitFor,
  within,
} from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import type { ReactNode } from "react";
import { describe, expect, it, vi } from "vitest";
import {
  BannerEditorPage,
  FaqEditorPage,
  LegalDocumentEditorPage,
} from "./ContentCollectionEditors";
import { ContentPageWorkspace } from "./ContentPageWorkspace";
import {
  ContactMessageDetailPage,
  ContactMessageQueuePage,
} from "./ContactMessagesPage";
import {
  adaptBanner,
  adaptContactMessageDetail,
  adaptContactMessageForTriage,
  adaptContentPage,
  adaptContentPageDetail,
  adaptContentPagePreview,
  adaptFaq,
  adaptLegalDocument,
} from "./model";

vi.mock("@shared/ui/confirmation-flow", () => ({
  requestConfirmation: vi.fn(async () => true),
  requestTextInput: vi.fn(async () => "Resolved safely"),
}));

const id = "00000000-0000-4000-8000-000000000001";
const secondId = "00000000-0000-4000-8000-000000000002";
const thirdId = "00000000-0000-4000-8000-000000000003";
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
const detail = adaptContentPageDetail({
  page,
  blocks: [
    {
      id: secondId,
      pageId: id,
      blockKey: "body",
      contentEn: "Body",
      contentAr: "المحتوى",
      type: "RICH_TEXT",
      sortOrder: 0,
      status: "ACTIVE",
      version: 1,
    },
    {
      id: thirdId,
      pageId: id,
      blockKey: "image",
      contentEn: "Image",
      contentAr: "صورة",
      type: "IMAGE",
      sortOrder: 1,
      status: "ACTIVE",
      version: 1,
    },
  ],
});
const preview = adaptContentPagePreview({
  ...detail,
  page,
  blocks: detail.blocks,
  previewedAt: "2026-09-01T00:00:00Z",
});

const renderRoute = (node: ReactNode) =>
  render(<MemoryRouter>{node}</MemoryRouter>);

describe("IFM content management workspaces", () => {
  it("renders page details and executes preview, reorder, and publication controls", async () => {
    const actions = {
      onCreate: vi.fn(async () => undefined),
      onUpdate: vi.fn(async () => undefined),
      onCreateBlock: vi.fn(async () => undefined),
      onUpdateBlock: vi.fn(async () => undefined),
      onReorderBlocks: vi.fn(async () => undefined),
      onPreview: vi.fn(async () => undefined),
      onPublish: vi.fn(async () => undefined),
      onUnpublish: vi.fn(async () => undefined),
    };
    const view = renderRoute(
      <ContentPageWorkspace
        locale="en"
        mode="detail"
        state="success"
        page={page}
        detail={detail}
        preview={preview}
        canManage
        canPreview
        canPublish
        submitting={false}
        {...actions}
      />,
    );
    fireEvent.click(screen.getByRole("button", { name: "Protected preview" }));
    fireEvent.click(screen.getByRole("button", { name: "Move down: body" }));
    fireEvent.click(screen.getByRole("button", { name: "Publish" }));
    await waitFor(() => expect(actions.onPublish).toHaveBeenCalledWith(id));
    expect(actions.onPreview).toHaveBeenCalledWith(id);
    expect(actions.onReorderBlocks).toHaveBeenCalledWith(id, [
      thirdId,
      secondId,
    ]);
    expect(screen.getByText(/Protected preview generated/)).toBeInTheDocument();
    view.unmount();

    const arabic = renderRoute(
      <ContentPageWorkspace
        locale="ar"
        mode="detail"
        state="success"
        page={page}
        detail={detail}
        preview={preview}
        canManage={false}
        canPreview={false}
        canPublish={false}
        submitting={false}
        {...actions}
      />,
    );
    expect(
      screen.getByRole("heading", { name: "تفاصيل الصفحة" }),
    ).toBeInTheDocument();
    arabic.unmount();
  });

  it("creates bilingual pages and renders loading, not-found, and permission states", async () => {
    const onCreate = vi.fn(async () => undefined);
    const common = {
      detail: null,
      preview: null,
      canPreview: false,
      canPublish: false,
      submitting: false,
      onCreate,
      onUpdate: vi.fn(async () => undefined),
      onCreateBlock: vi.fn(async () => undefined),
      onUpdateBlock: vi.fn(async () => undefined),
      onReorderBlocks: vi.fn(async () => undefined),
      onPreview: vi.fn(async () => undefined),
      onPublish: vi.fn(async () => undefined),
      onUnpublish: vi.fn(async () => undefined),
    };
    let view = renderRoute(
      <ContentPageWorkspace
        locale="en"
        mode="create"
        state="success"
        page={null}
        canManage
        {...common}
      />,
    );
    fireEvent.change(screen.getByLabelText("Slug"), {
      target: { value: "our-story" },
    });
    const titleInputs = within(
      screen.getByRole("group", { name: "Title / العنوان" }),
    ).getAllByRole("textbox");
    fireEvent.change(titleInputs[0]!, { target: { value: "Our story" } });
    fireEvent.change(titleInputs[1]!, { target: { value: "قصتنا" } });
    const bodyInputs = within(
      screen.getByRole("group", { name: "Body / المحتوى" }),
    ).getAllByRole("textbox");
    fireEvent.change(bodyInputs[0]!, { target: { value: "Story body" } });
    fireEvent.change(bodyInputs[1]!, { target: { value: "نص القصة" } });
    fireEvent.submit(
      screen.getByRole("button", { name: "Save page" }).closest("form")!,
    );
    await waitFor(() =>
      expect(onCreate).toHaveBeenCalledWith(
        expect.objectContaining({ slug: "our-story" }),
      ),
    );
    view.unmount();

    for (const [state, text, mode, canManage] of [
      ["loading", "Loading…", "detail", false],
      ["not-found", "Page unavailable", "detail", false],
      ["success", "Content access is unavailable", "edit", false],
    ] as const) {
      view = renderRoute(
        <ContentPageWorkspace
          locale="en"
          mode={mode}
          state={state}
          page={null}
          canManage={canManage}
          {...common}
        />,
      );
      expect(screen.getByText(text)).toBeInTheDocument();
      view.unmount();
    }
  });

  it("renders privacy-minimal contact queues and resolves on-demand details", async () => {
    const queue = [
      adaptContactMessageForTriage({
        id,
        sourcePage: "contact",
        sourceApp: "spa",
        status: "NEW",
        submittedAt: "2026-09-01T00:00:00Z",
      }),
    ];
    const message = adaptContactMessageDetail({
      id,
      senderName: "Customer",
      senderPhone: null,
      senderEmail: "masked@example.test",
      subject: "Question",
      messageBody: "Private body",
      sourcePage: "contact",
      sourceApp: "spa",
      status: "NEW",
      submittedAt: "2026-09-01T00:00:00Z",
      resolvedBy: null,
      resolvedAt: null,
      resolutionNote: null,
    });
    const onResolve = vi.fn(async () => undefined);
    let view = renderRoute(
      <ContactMessageQueuePage
        locale="en"
        messages={queue}
        canManage={false}
      />,
    );
    expect(screen.getByRole("status")).toHaveTextContent(
      "requires content management permission",
    );
    view.unmount();
    view = renderRoute(
      <ContactMessageQueuePage locale="ar" messages={[]} canManage />,
    );
    expect(
      screen.getByRole("heading", { name: "صندوق الوارد فارغ" }),
    ).toBeInTheDocument();
    view.unmount();
    view = renderRoute(
      <ContactMessageDetailPage
        locale="en"
        detail={message}
        submitting={false}
        canManage
        onResolve={onResolve}
      />,
    );
    fireEvent.click(screen.getByRole("button", { name: "Resolve message" }));
    await waitFor(() =>
      expect(onResolve).toHaveBeenCalledWith(id, "Resolved safely"),
    );
    view.unmount();
    view = renderRoute(
      <ContactMessageDetailPage
        locale="ar"
        detail={null}
        submitting={false}
        canManage={false}
        onResolve={onResolve}
      />,
    );
    expect(screen.getByRole("status")).toHaveTextContent("جارٍ التحميل");
    view.unmount();
  });

  it("manages banners, FAQs, and immutable legal document releases", async () => {
    const banner = adaptBanner({
      id,
      brandId: secondId,
      titleEn: "Offer",
      titleAr: "عرض",
      imageFileId: thirdId,
      targetUrl: "/offers",
      status: "ACTIVE",
      version: 1,
    });
    const faq = adaptFaq({
      id,
      questionEn: "Hours?",
      questionAr: "الساعات؟",
      answerEn: "Always",
      answerAr: "دائماً",
      sortOrder: 0,
      status: "INACTIVE",
      version: 1,
    });
    const document = adaptLegalDocument({
      id,
      type: "PRIVACY_POLICY",
      version: "1.0",
      titleEn: "Privacy",
      titleAr: "الخصوصية",
      bodyEn: "Body",
      bodyAr: "المحتوى",
      status: "DRAFT",
      publishedAt: null,
      lockVersion: 1,
    });
    const onCreate = vi.fn(async () => undefined),
      onUpdate = vi.fn(async () => undefined),
      onPublish = vi.fn(async () => undefined);
    let view = renderRoute(
      <BannerEditorPage
        locale="en"
        brandId={secondId}
        banners={[banner]}
        canManage
        submitting={false}
        onCreate={onCreate}
        onUpdate={onUpdate}
      />,
    );
    fireEvent.click(screen.getByRole("button", { name: "Save" }));
    fireEvent.change(screen.getByLabelText("English title"), {
      target: { value: "New offer" },
    });
    fireEvent.change(screen.getByLabelText("العنوان العربي"), {
      target: { value: "عرض جديد" },
    });
    fireEvent.change(screen.getByLabelText("Image file ID"), {
      target: { value: thirdId },
    });
    fireEvent.change(screen.getByLabelText("Target URL"), {
      target: { value: "/new" },
    });
    fireEvent.submit(
      screen.getByRole("button", { name: "Create banner" }).closest("form")!,
    );
    await waitFor(() =>
      expect(onCreate).toHaveBeenCalledWith(
        expect.objectContaining({ titleEn: "New offer", targetUrl: "/new" }),
      ),
    );
    view.unmount();

    view = renderRoute(
      <FaqEditorPage
        locale="en"
        faqs={[faq]}
        canManage
        canPublish
        submitting={false}
        onCreate={onCreate}
        onUpdate={onUpdate}
        onPublish={onPublish}
      />,
    );
    fireEvent.click(screen.getByRole("button", { name: "Save" }));
    fireEvent.click(screen.getByRole("button", { name: "Publish" }));
    await waitFor(() => expect(onPublish).toHaveBeenCalledWith(id));
    view.unmount();

    view = renderRoute(
      <LegalDocumentEditorPage
        locale="ar"
        documents={[document]}
        canManage
        canPublishLegal
        submitting={false}
        onCreate={onCreate}
        onUpdate={onUpdate}
        onPublish={onPublish}
      />,
    );
    fireEvent.click(screen.getByRole("button", { name: "حفظ المسودة" }));
    fireEvent.click(screen.getByRole("button", { name: "نشر الإصدار" }));
    await waitFor(() => expect(onPublish).toHaveBeenCalledTimes(2));
    expect(
      screen.getByRole("heading", { name: "المستندات القانونية" }),
    ).toBeInTheDocument();
    view.unmount();
  });
});
