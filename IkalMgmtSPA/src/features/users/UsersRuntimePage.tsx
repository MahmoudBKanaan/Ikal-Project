import type { CurrentScope } from "@shared/scope/current-scope";
import { useBackendResource } from "@shared/api/use-backend-resource";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useState } from "react";
import {
  activateUser,
  assignUserRole,
  assignUserScope,
  createInternalUser,
  disableUser,
  loadEffectiveAccess,
  loadUser,
  loadUserSessions,
  loadUsers,
  removeUserRole,
  removeUserScope,
  revokeUserSessions,
  updateUser,
  type EffectiveAccess,
  type ProvisionInternalUserRequest,
} from "./api";
import { UsersPage } from "./UsersPage";
import type { UserDirectoryRow, UserSessionRow, UsersState } from "./model";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";
import { notifyAccessChanged } from "@shared/auth/access-events";

export function UsersRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [generation, setGeneration] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const [access, setAccess] = useState<EffectiveAccess | null>(null);
  const [detail, setDetail] = useState<UserDirectoryRow | null>(null);
  const [sessions, setSessions] = useState<readonly UserSessionRow[]>([]);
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
      notifyAccessChanged();
      setGeneration((v) => v + 1);
    } finally {
      setSubmitting(false);
    }
  };
  const canManage = sessionHasPermission(
    props.session,
    Permission.SecurityUserManage,
  );
  const canManageScopes = sessionHasPermission(
    props.session,
    Permission.SecurityScopeManage,
  );
  return (
    <UsersPage
      {...props}
      state={submitting ? { kind: "submitting" } : state}
      access={access}
      detail={detail}
      sessions={sessions}
      canManage={canManage}
      canManageScopes={canManageScopes}
      currentUserId={props.session?.userId ?? null}
      onCreate={(body: ProvisionInternalUserRequest) => {
        void mutate(() => createInternalUser(props.locale, body));
      }}
      onUpdate={(id, name) => {
        void mutate(() => updateUser(props.locale, id, { displayName: name }));
      }}
      onDisable={(id, reason) => {
        void mutate(() => disableUser(props.locale, id, reason));
      }}
      onActivate={(id) => {
        void mutate(() => activateUser(props.locale, id));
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
      onOpenDetail={(id) => {
        void Promise.all([
          loadUser(props.locale, id),
          loadUserSessions(props.locale, id).catch(() => []),
          loadEffectiveAccess(props.locale, id).catch(() => null),
        ]).then(([user, nextSessions, nextAccess]) => {
          setDetail(user);
          setSessions(nextSessions);
          setAccess(nextAccess);
        });
      }}
      onListSessions={(id) => {
        void loadUserSessions(props.locale, id).then(setSessions);
      }}
      onRevoke={(id) => {
        void mutate(() => revokeUserSessions(props.locale, id));
      }}
    />
  );
}

export default UsersRuntimePage;
