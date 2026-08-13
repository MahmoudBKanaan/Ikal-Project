import type { CurrentScope } from "@shared/scope/current-scope";
import { useBackendResource } from "@shared/api/use-backend-resource";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useState } from "react";
import { assignScopeToUser, loadScopes, removeScopeFromUser } from "./api";
import { loadEffectiveAccess, type EffectiveAccess } from "@features/users/api";
import { ScopesPage } from "./ScopesPage";
import type { ScopesState } from "./model";

export function ScopesRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [generation, setGeneration] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const [access, setAccess] = useState<EffectiveAccess | null>(null);
  const result = useBackendResource(
    JSON.stringify([props.locale, props.scope, generation]),
    (signal) => loadScopes(props.locale, signal),
  );
  const state: ScopesState =
    result.kind === "success"
      ? result.value.length === 0
        ? { kind: "empty" }
        : { kind: "success", scopes: result.value }
      : result;
  const mutate = async (fn: () => Promise<unknown>) => {
    if (submitting) return;
    setSubmitting(true);
    try {
      await fn();
      setGeneration((v) => v + 1);
    } finally {
      setSubmitting(false);
    }
  };
  const mayManage =
    props.session?.effectivePermissions.includes("security.scope.manage") ??
    false;
  return (
    <ScopesPage
      {...props}
      state={submitting ? { kind: "submitting" } : state}
      mayManage={mayManage}
      access={access}
      onAssign={(u, s) => {
        void mutate(() => assignScopeToUser(props.locale, u, s));
      }}
      onRemove={(u, s) => {
        void mutate(() => removeScopeFromUser(props.locale, u, s));
      }}
      onPreview={(u) => {
        void loadEffectiveAccess(props.locale, u).then(setAccess);
      }}
    />
  );
}

export default ScopesRuntimePage;
