import type { CurrentScope } from "@shared/scope/current-scope";
import { useBackendResource } from "@shared/api/use-backend-resource";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useState } from "react";
import {
  assignUserRole,
  assignUserScope,
  createInternalUser,
  disableUser,
  loadEffectiveAccess,
  loadUsers,
  removeUserRole,
  removeUserScope,
  revokeUserSessions,
  updateUser,
  type EffectiveAccess,
  type ProvisionInternalUserRequest,
} from "./api";
import { UsersPage } from "./UsersPage";
import type { UsersState } from "./model";

export function UsersRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [generation, setGeneration] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const [access, setAccess] = useState<EffectiveAccess | null>(null);
  const result = useBackendResource(
    JSON.stringify([props.locale, props.scope, generation]),
    (signal) => loadUsers(props.locale, signal),
  );
  const state: UsersState =
    result.kind === "success"
      ? result.value.length === 0
        ? { kind: "empty" }
        : { kind: "success", users: result.value }
      : result;
  const mutate = async (action: () => Promise<unknown>) => {
    if (submitting) return;
    setSubmitting(true);
    try {
      await action();
      setGeneration((v) => v + 1);
    } finally {
      setSubmitting(false);
    }
  };
  const canManage =
    props.session?.effectivePermissions.includes("security.user.manage") ??
    false;
  const canManageScopes =
    props.session?.effectivePermissions.includes("security.scope.manage") ??
    false;
  return (
    <UsersPage
      {...props}
      state={submitting ? { kind: "submitting" } : state}
      access={access}
      canManage={canManage}
      canManageScopes={canManageScopes}
      onCreate={(body: ProvisionInternalUserRequest) => {
        void mutate(() => createInternalUser(props.locale, body));
      }}
      onUpdate={(id, name) => {
        void mutate(() => updateUser(props.locale, id, { displayName: name }));
      }}
      onDisable={(id, reason) => {
        void mutate(() => disableUser(props.locale, id, reason));
      }}
      onAssignRole={(u, r) => {
        void mutate(() => assignUserRole(props.locale, u, r));
      }}
      onRemoveRole={(u, r) => {
        void mutate(() => removeUserRole(props.locale, u, r));
      }}
      onAssignScope={(u, s) => {
        void mutate(() => assignUserScope(props.locale, u, s));
      }}
      onRemoveScope={(u, s) => {
        void mutate(() => removeUserScope(props.locale, u, s));
      }}
      onPreview={(id) => {
        void loadEffectiveAccess(props.locale, id).then(setAccess);
      }}
      onRevoke={(id) => {
        void mutate(() => revokeUserSessions(props.locale, id));
      }}
    />
  );
}

export default UsersRuntimePage;
