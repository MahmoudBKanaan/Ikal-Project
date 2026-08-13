import type { CurrentScope } from "@shared/scope/current-scope";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useState } from "react";
import { useBackendResource } from "@shared/api/use-backend-resource";
import {
  createContentPage,
  loadContactMessages,
  loadContentPages,
  publishContentPage,
  updateContentPage,
  type ContentPageWriteRequest,
} from "./api";
import { PublicContentPage } from "./ContentPage";
import type { PublicContentState } from "./model";

export function ContentRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [generation, setGeneration] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const canReadContactMessages =
    props.session?.effectivePermissions.includes(
      "content.contact_message.read",
    ) ?? false;
  const result = useBackendResource(
    JSON.stringify([
      props.locale,
      props.scope,
      canReadContactMessages,
      generation,
    ]),
    async (signal) => {
      const [pages, contactMessages] = await Promise.all([
        loadContentPages(props.locale, signal),
        canReadContactMessages
          ? loadContactMessages(props.locale, signal)
          : Promise.resolve([]),
      ]);
      return { pages, contactMessages };
    },
  );
  const state: PublicContentState =
    result.kind === "success"
      ? result.value.pages.length === 0
        ? { kind: "empty" }
        : { kind: "success", pages: result.value.pages }
      : result;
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
  return (
    <PublicContentPage
      {...props}
      canManage={
        props.session?.effectivePermissions.includes("content.manage") ?? false
      }
      contactMessages={
        result.kind === "success" ? result.value.contactMessages : []
      }
      onCreate={(body: ContentPageWriteRequest) =>
        mutate(() => createContentPage(props.locale, body))
      }
      onPublish={(pageId) =>
        mutate(() => publishContentPage(props.locale, pageId))
      }
      onUpdate={(pageId, body) =>
        mutate(() => updateContentPage(props.locale, pageId, body))
      }
      submitting={submitting}
      state={state}
    />
  );
}

export default ContentRuntimePage;
