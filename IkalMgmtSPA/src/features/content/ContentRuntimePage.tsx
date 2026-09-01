import { useState } from "react";
import { useLocation, useNavigate } from "react-router-dom";
import type { CurrentScope } from "@shared/scope/current-scope";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useBackendResource } from "@shared/api/use-backend-resource";
import {
  createBanner,
  createContentBlock,
  createContentPage,
  createFaq,
  createLegalDocument,
  loadBanners,
  loadContactMessageDetail,
  loadContactMessages,
  loadContentPageDetail,
  loadContentPages,
  loadFaqs,
  loadLegalDocuments,
  loadLuqmaBrandId,
  previewContentPage,
  publishContentPage,
  publishFaq,
  publishLegalDocument,
  reorderContentBlocks,
  resolveContactMessage,
  unpublishContentPage,
  updateBanner,
  updateContentBlock,
  updateContentPage,
  updateFaq,
  updateLegalDocument,
  type ContentBlockWriteRequest,
  type ContentPageWriteRequest,
} from "./api";
import { PublicContentPage } from "./ContentPage";
import { ContentPageWorkspace } from "./ContentPageWorkspace";
import {
  BannerEditorPage,
  FaqEditorPage,
  LegalDocumentEditorPage,
} from "./ContentCollectionEditors";
import {
  ContactMessageDetailPage,
  ContactMessageQueuePage,
} from "./ContactMessagesPage";
import { HeroCarouselManager } from "./HeroCarouselManager";
import { contentAccess, type PublicContentState } from "./model";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  normalizePermissionSet,
  sessionHasPermission,
} from "@shared/permissions/permission-set";
import {
  contentPageIdFromPath,
  contactMessageIdFromPath,
  resolveRoute,
} from "@routes/route-config";

export function ContentRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const location = useLocation();
  const navigate = useNavigate();
  const route = resolveRoute(location.pathname);
  const pageId = contentPageIdFromPath(location.pathname);
  const messageId = contactMessageIdFromPath(location.pathname);
  const [generation, setGeneration] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const [preview, setPreview] = useState<Awaited<
    ReturnType<typeof previewContentPage>
  > | null>(null);
  const access = contentAccess(
    normalizePermissionSet(props.session?.effectivePermissions ?? []),
  );
  const mayResolveLuqmaBrand = sessionHasPermission(
    props.session,
    Permission.BrandRead,
  );
  const luqmaBrand = useBackendResource(
    JSON.stringify([
      props.locale,
      props.scope.company?.id,
      route,
      mayResolveLuqmaBrand,
    ]),
    (signal) =>
      route === "luqma-content" &&
      mayResolveLuqmaBrand &&
      props.scope.company !== null
        ? loadLuqmaBrandId(props.locale, props.scope.company.id, signal)
        : Promise.resolve(null),
  );
  const pagesResult = useBackendResource(
    JSON.stringify([
      props.locale,
      props.scope,
      generation,
      route,
      access.mayRead,
    ]),
    (signal) =>
      route === "ikal-content" && access.mayRead
        ? loadContentPages(props.locale, signal)
        : Promise.resolve([]),
  );
  const collections = useBackendResource(
    JSON.stringify([props.locale, generation, route, access.mayRead]),
    async (signal) => {
      if (route === "content-banners") {
        return {
          banners: await loadBanners(props.locale, signal),
          faqs: [],
          legal: [],
        };
      }
      if (route === "content-faqs") {
        return {
          banners: [],
          faqs: await loadFaqs(props.locale, signal),
          legal: [],
        };
      }
      if (route === "content-legal") {
        return {
          banners: [],
          faqs: [],
          legal: await loadLegalDocuments(props.locale, signal),
        };
      }
      return { banners: [], faqs: [], legal: [] };
    },
  );
  const contactQueue = useBackendResource(
    JSON.stringify([
      props.locale,
      generation,
      route,
      access.mayReadContactMessages,
    ]),
    (signal) =>
      route === "content-contact-messages" && access.mayReadContactMessages
        ? loadContactMessages(props.locale, signal)
        : Promise.resolve([]),
  );
  const contactDetail = useBackendResource(
    JSON.stringify([
      props.locale,
      messageId,
      generation,
      route,
      access.mayReadContactMessages,
    ]),
    () =>
      messageId !== null &&
      route === "content-contact-message-detail" &&
      access.mayReadContactMessages
        ? loadContactMessageDetail(props.locale, messageId)
        : Promise.resolve(null),
  );
  const pageDetail = useBackendResource(
    JSON.stringify([props.locale, pageId, generation, route]),
    (signal) =>
      pageId === null ||
      (route !== "content-page-detail" && route !== "content-page-editor")
        ? Promise.resolve(null)
        : loadContentPageDetail(props.locale, pageId, signal),
  );
  const state: PublicContentState = !access.mayRead
    ? { kind: "permission-limited" }
    : pagesResult.kind === "success"
      ? pagesResult.value.length === 0
        ? { kind: "empty" }
        : { kind: "success", pages: pagesResult.value }
      : pagesResult;
  const mutate = async (operation: () => Promise<unknown>) => {
    if (submitting) return;
    setSubmitting(true);
    try {
      await operation();
      setGeneration((value) => value + 1);
    } finally {
      setSubmitting(false);
    }
  };
  const workspaceState: PublicContentState["kind"] =
    pageDetail.kind === "loading"
      ? "loading"
      : pageDetail.kind === "success"
        ? pageDetail.value === null && route !== "content-page-create"
          ? "not-found"
          : "success"
        : pageDetail.kind;
  if (
    route === "content-page-create" ||
    route === "content-page-detail" ||
    route === "content-page-editor"
  ) {
    return (
      <ContentPageWorkspace
        canManage={access.mayManage}
        canPreview={access.mayPreview}
        canPublish={access.mayPublish}
        detail={pageDetail.kind === "success" ? pageDetail.value : null}
        locale={props.locale}
        mode={
          route === "content-page-create"
            ? "create"
            : route === "content-page-editor"
              ? "edit"
              : "detail"
        }
        onCreate={async (body: ContentPageWriteRequest) => {
          const created = await createContentPage(props.locale, body);
          setGeneration((value) => value + 1);
          void navigate(`/content/ikal/pages/${created.id}/edit`);
        }}
        onCreateBlock={(id, body: ContentBlockWriteRequest) =>
          mutate(() => createContentBlock(props.locale, id, body))
        }
        onPreview={async (id) => {
          setPreview(await previewContentPage(props.locale, id));
        }}
        onPublish={(id) => mutate(() => publishContentPage(props.locale, id))}
        onReorderBlocks={(id, blockIds) =>
          mutate(() => reorderContentBlocks(props.locale, id, blockIds))
        }
        onUnpublish={(id) =>
          mutate(() => unpublishContentPage(props.locale, id))
        }
        onUpdate={(id, body) =>
          mutate(() => updateContentPage(props.locale, id, body))
        }
        onUpdateBlock={(id, body) =>
          mutate(() => updateContentBlock(props.locale, id, body))
        }
        page={
          pageDetail.kind === "success"
            ? (pageDetail.value?.page ?? null)
            : null
        }
        preview={preview}
        state={workspaceState}
        submitting={submitting}
      />
    );
  }
  if (route === "content-banners") {
    return (
      <BannerEditorPage
        banners={
          collections.kind === "success" ? collections.value.banners : []
        }
        brandId={props.scope.brand?.id ?? null}
        canManage={access.mayManage}
        locale={props.locale}
        onCreate={(body) => mutate(() => createBanner(props.locale, body))}
        onUpdate={(id, body) =>
          mutate(() => updateBanner(props.locale, id, body))
        }
        submitting={submitting}
      />
    );
  }
  if (route === "content-faqs") {
    return (
      <FaqEditorPage
        canManage={access.mayManage}
        canPublish={access.mayPublish}
        faqs={collections.kind === "success" ? collections.value.faqs : []}
        locale={props.locale}
        onCreate={(body) => mutate(() => createFaq(props.locale, body))}
        onPublish={(id) => mutate(() => publishFaq(props.locale, id))}
        onUpdate={(id, body) => mutate(() => updateFaq(props.locale, id, body))}
        submitting={submitting}
      />
    );
  }
  if (route === "content-legal") {
    return (
      <LegalDocumentEditorPage
        canManage={access.mayManage}
        canPublishLegal={access.mayPublishLegal}
        documents={
          collections.kind === "success" ? collections.value.legal : []
        }
        locale={props.locale}
        onCreate={(body) =>
          mutate(() => createLegalDocument(props.locale, body))
        }
        onPublish={(id) => mutate(() => publishLegalDocument(props.locale, id))}
        onUpdate={(id, body) =>
          mutate(() => updateLegalDocument(props.locale, id, body))
        }
        submitting={submitting}
      />
    );
  }
  if (route === "content-contact-messages") {
    return (
      <ContactMessageQueuePage
        canManage={access.mayManage}
        locale={props.locale}
        messages={contactQueue.kind === "success" ? contactQueue.value : []}
      />
    );
  }
  if (route === "content-contact-message-detail") {
    return (
      <ContactMessageDetailPage
        canManage={access.mayManage}
        detail={contactDetail.kind === "success" ? contactDetail.value : null}
        locale={props.locale}
        onResolve={(id, note) =>
          mutate(() => resolveContactMessage(props.locale, id, note))
        }
        submitting={submitting}
      />
    );
  }
  if (route === "luqma-content") {
    return (
      <HeroCarouselManager
        brandId={luqmaBrand.kind === "success" ? luqmaBrand.value : null}
        brandLookupState={
          luqmaBrand.kind === "loading"
            ? "loading"
            : luqmaBrand.kind === "success" && luqmaBrand.value !== null
              ? "ready"
              : "unavailable"
        }
        canManage={access.mayManage}
        canManageFiles={access.mayManageFiles}
        canPublishLegal={access.mayPublishLegal}
        canRead={access.mayRead}
        locale={props.locale}
      />
    );
  }
  return (
    <PublicContentPage
      canManage={access.mayManage}
      canManageBrand={sessionHasPermission(
        props.session,
        Permission.BrandManage,
      )}
      canPreview={access.mayPreview}
      canPublish={access.mayPublish}
      canReadBrand={sessionHasPermission(props.session, Permission.BrandRead)}
      canReadContactMessages={access.mayReadContactMessages}
      locale={props.locale}
      onPublish={(id) => mutate(() => publishContentPage(props.locale, id))}
      onUnpublish={(id) => mutate(() => unpublishContentPage(props.locale, id))}
      scope={props.scope}
      state={state}
      submitting={submitting}
    />
  );
}

export default ContentRuntimePage;
