import type { CurrentScope } from "@shared/scope/current-scope";
import { useBackendResource } from "@shared/api/use-backend-resource";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useState } from "react";
import {
  assignScopeToUser,
  loadScopeDetail,
  loadScopes,
  removeScopeFromUser,
} from "./api";
import { loadEffectiveAccess, type EffectiveAccess } from "@features/users/api";
import { loadUsers } from "@features/users/api";
import { ScopesPage } from "./ScopesPage";
import type { AccessScopeListItem, ScopesState } from "./model";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";
import { notifyAccessChanged } from "@shared/auth/access-events";

export function ScopesRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [generation, setGeneration] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const [access, setAccess] = useState<EffectiveAccess | null>(null);
  const [detail, setDetail] = useState<AccessScopeListItem | null>(null);
  const [selectedUserId, setSelectedUserId] = useState<string | null>(null);
  const mayManage = sessionHasPermission(
    props.session,
    Permission.SecurityScopeManage,
  );
  const mayReadUsers = sessionHasPermission(
    props.session,
    Permission.SecurityUserRead,
  );
  const result = useBackendResource(
    JSON.stringify([props.locale, props.scope, generation]),
    (signal) => loadScopes(props.locale, signal),
  );
  const usersResult = useBackendResource(
    JSON.stringify([
      "scope-users",
      props.locale,
      props.scope,
      mayReadUsers,
      generation,
    ]),
    (signal) =>
      mayReadUsers ? loadUsers(props.locale, signal) : Promise.resolve([]),
  );
  const state: ScopesState =
    result.kind === "success"
      ? result.value.length === 0
        ? { kind: "empty" }
        : { kind: "success", scopes: result.value }
      : result;
  const preview = async (userId: string) => {
    const nextAccess = await loadEffectiveAccess(props.locale, userId);
    setAccess(nextAccess);
  };
  const mutate = async (userId: string, fn: () => Promise<unknown>) => {
    if (submitting) return;
    setSubmitting(true);
    try {
      await fn();
      notifyAccessChanged();
      setGeneration((v) => v + 1);
      await preview(userId);
    } finally {
      setSubmitting(false);
    }
  };
  return (
    <ScopesPage
      {...props}
      state={submitting ? { kind: "submitting" } : state}
      mayManage={mayManage}
      mayReadUsers={mayReadUsers}
      users={usersResult.kind === "success" ? usersResult.value : []}
      selectedUserId={selectedUserId}
      access={access}
      detail={detail}
      onSelect={(id) => {
        void loadScopeDetail(props.locale, id).then(setDetail);
      }}
      onAssign={(u, s) => {
        void mutate(u, () => assignScopeToUser(props.locale, u, s));
      }}
      onRemove={(u, s) => {
        void mutate(u, () => removeScopeFromUser(props.locale, u, s));
      }}
      onPreview={(u) => {
        void preview(u);
      }}
      onUserChange={(userId) => {
        setSelectedUserId(userId);
        setAccess(null);
        setDetail(null);
        if (userId) void preview(userId);
      }}
    />
  );
}

export default ScopesRuntimePage;
