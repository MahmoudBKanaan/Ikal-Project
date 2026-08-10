import { useState } from "react";

import { useBackendResource } from "@shared/api/use-backend-resource";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";

import {
  loadNotificationTemplates,
  loadSettingsSession,
  revokeAllCurrentUserSessions,
} from "./api";
import { SettingsPage } from "./SettingsPage";
import type { SettingsState } from "./model";

export function SettingsRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
  readonly onSessionRevoked: () => Promise<void>;
}) {
  const [submitting, setSubmitting] = useState(false);
  const mayReadTemplates =
    props.session?.effectivePermissions.includes("notification.read") ?? false;
  const result = useBackendResource(
    JSON.stringify([props.locale, props.scope, mayReadTemplates]),
    async (signal) => {
      const [session, templates] = await Promise.all([
        loadSettingsSession(props.locale, signal),
        mayReadTemplates
          ? loadNotificationTemplates(props.locale, signal)
          : Promise.resolve([]),
      ]);
      return { session, templates };
    },
  );
  const state: SettingsState =
    result.kind === "success"
      ? { kind: "success" }
      : result.kind === "not-found"
        ? { kind: "integration-error" }
        : result;

  const revokeAll = async () => {
    if (submitting) return;
    setSubmitting(true);
    try {
      await revokeAllCurrentUserSessions(props.locale);
      await props.onSessionRevoked();
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <SettingsPage
      locale={props.locale}
      notifications={result.kind === "success" ? result.value.templates : []}
      onRevokeAll={() => {
        void revokeAll();
      }}
      permissions={new Set(props.session?.effectivePermissions ?? [])}
      scope={props.scope}
      session={result.kind === "success" ? result.value.session : null}
      state={submitting ? { kind: "submitting" } : state}
    />
  );
}

export default SettingsRuntimePage;
