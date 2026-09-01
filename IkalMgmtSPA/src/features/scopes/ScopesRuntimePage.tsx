import type { CurrentScope } from "@shared/scope/current-scope";
import { useBackendResource } from "@shared/api/use-backend-resource";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useCallback, useRef, useState } from "react";
import {
  assignScopeToUser,
  loadScopeDetail,
  loadScopes,
  removeScopeFromUser,
} from "./api";
import { loadEffectiveAccess, type EffectiveAccess } from "@features/users/api";
import { loadUsers } from "@features/users/api";
import { ScopesPage } from "./ScopesPage";
import {
  reconcileExactEffectiveScope,
  type AccessScopeListItem,
  type ScopesState,
} from "./model";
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
  const [detailStatus, setDetailStatus] = useState<
    "idle" | "loading" | "success" | "error"
  >("idle");
  const detailRequest = useRef(0);
  const [selectedUserId, setSelectedUserId] = useState<string | null>(null);
  const mayManage = sessionHasPermission(
    props.session,
    Permission.SecurityScopeManage,
  );
  const mayReadUsers = sessionHasPermission(
    props.session,
    Permission.SecurityUserRead,
  );
  const privilegedAdministrator =
    sessionHasPermission(props.session, Permission.SystemAdmin) ||
    sessionHasPermission(props.session, Permission.SecurityPermissionManage);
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
  const mutate = async (
    userId: string,
    scopeId: string,
    assigned: boolean,
    fn: () => Promise<unknown>,
  ) => {
    if (submitting) return;
    setSubmitting(true);
    try {
      await fn();
      const catalogueItem =
        result.kind === "success"
          ? (result.value.find((item) => item.accessScopeId === scopeId) ??
            null)
          : null;
      if (catalogueItem !== null) {
        setAccess((current) =>
          reconcileExactEffectiveScope(
            current,
            userId,
            catalogueItem,
            assigned,
          ),
        );
      }
      setGeneration((v) => v + 1);
      if (props.session?.userId === userId) notifyAccessChanged();
      try {
        await preview(userId);
      } catch {
        // The write already succeeded. Keep the exact optimistic projection;
        // the generation refresh provides another authoritative read.
      }
    } finally {
      setSubmitting(false);
    }
  };
  const closeDetail = useCallback(() => {
    detailRequest.current += 1;
    setDetail(null);
    setDetailStatus("idle");
  }, []);
  const openDetail = (id: string) => {
    const catalogueItem =
      result.kind === "success"
        ? (result.value.find((item) => item.accessScopeId === id) ?? null)
        : null;
    if (catalogueItem === null) return;
    const request = detailRequest.current + 1;
    detailRequest.current = request;
    setDetail(catalogueItem);
    setDetailStatus("loading");
    void loadScopeDetail(props.locale, id).then(
      (loaded) => {
        if (detailRequest.current !== request) return;
        setDetail(loaded);
        setDetailStatus("success");
      },
      () => {
        if (detailRequest.current !== request) return;
        setDetailStatus("error");
      },
    );
  };
  return (
    <ScopesPage
      {...props}
      state={submitting ? { kind: "submitting" } : state}
      mayManage={mayManage}
      mayReadUsers={mayReadUsers}
      privilegedAdministrator={privilegedAdministrator}
      users={usersResult.kind === "success" ? usersResult.value : []}
      selectedUserId={selectedUserId}
      access={access}
      detail={detail}
      detailStatus={detailStatus}
      onCloseDetail={closeDetail}
      onRetryDetail={() => {
        if (detail) openDetail(detail.accessScopeId);
      }}
      onSelect={(id) => {
        openDetail(id);
      }}
      onAssign={(u, s) => {
        return mutate(u, s, true, () => assignScopeToUser(props.locale, u, s));
      }}
      onRemove={(u, s) => {
        return mutate(u, s, false, () =>
          removeScopeFromUser(props.locale, u, s),
        );
      }}
      onPreview={(u) => {
        void preview(u);
      }}
      onUserChange={(userId) => {
        setSelectedUserId(userId);
        setAccess(null);
        closeDetail();
        if (userId) void preview(userId);
      }}
    />
  );
}

export default ScopesRuntimePage;
