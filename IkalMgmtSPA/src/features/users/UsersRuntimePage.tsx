import type { CurrentScope } from "@shared/scope/current-scope";
import { useBackendResource } from "@shared/api/use-backend-resource";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useCallback, useRef, useState } from "react";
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
import {
  UsersPage,
  type UserInspectorState,
  type UserInspectorView,
} from "./UsersPage";
import type { UserDirectoryRow, UserSessionRow, UsersState } from "./model";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";
import { notifyAccessChanged } from "@shared/auth/access-events";
import { loadRoles } from "@features/roles/api";
import { loadScopes } from "@features/scopes/api";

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
  const [inspector, setInspector] = useState<UserInspectorState | null>(null);
  const inspectorRequest = useRef(0);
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
  const canReadRoles =
    canManage ||
    sessionHasPermission(props.session, Permission.SecurityRoleRead);
  const canReadScopes =
    canManageScopes ||
    sessionHasPermission(props.session, Permission.SecurityScopeRead);
  const roleCatalogue = useBackendResource(
    JSON.stringify(["provisioning-roles", props.locale, canReadRoles]),
    (signal) =>
      canReadRoles ? loadRoles(props.locale, signal) : Promise.resolve([]),
  );
  const scopeCatalogue = useBackendResource(
    JSON.stringify(["provisioning-scopes", props.locale, canReadScopes]),
    (signal) =>
      canReadScopes ? loadScopes(props.locale, signal) : Promise.resolve([]),
  );
  const beginInspectorRequest = (
    view: UserInspectorView,
    userId: string,
    userLabel: string,
  ) => {
    const requestId = inspectorRequest.current + 1;
    inspectorRequest.current = requestId;
    setInspector({ view, userId, userLabel, status: "loading" });
    return requestId;
  };
  const finishInspectorRequest = (
    requestId: number,
    next: UserInspectorState,
  ) => {
    if (inspectorRequest.current === requestId) setInspector(next);
  };
  const openDetail = (userId: string, userLabel: string) => {
    const requestId = beginInspectorRequest("detail", userId, userLabel);
    setDetail(null);
    void loadUser(props.locale, userId).then(
      (user) => {
        if (inspectorRequest.current !== requestId) return;
        setDetail(user);
        finishInspectorRequest(requestId, {
          view: "detail",
          userId,
          userLabel,
          status: "success",
        });
      },
      () => {
        finishInspectorRequest(requestId, {
          view: "detail",
          userId,
          userLabel,
          status: "error",
        });
      },
    );
  };
  const openEffectiveAccess = (userId: string, userLabel: string) => {
    const requestId = beginInspectorRequest("access", userId, userLabel);
    setAccess(null);
    void loadEffectiveAccess(props.locale, userId).then(
      (nextAccess) => {
        if (inspectorRequest.current !== requestId) return;
        setAccess(nextAccess);
        finishInspectorRequest(requestId, {
          view: "access",
          userId,
          userLabel,
          status: "success",
        });
      },
      () => {
        finishInspectorRequest(requestId, {
          view: "access",
          userId,
          userLabel,
          status: "error",
        });
      },
    );
  };
  const openSessions = (userId: string, userLabel: string) => {
    const requestId = beginInspectorRequest("sessions", userId, userLabel);
    setSessions([]);
    void loadUserSessions(props.locale, userId).then(
      (nextSessions) => {
        if (inspectorRequest.current !== requestId) return;
        setSessions(nextSessions);
        finishInspectorRequest(requestId, {
          view: "sessions",
          userId,
          userLabel,
          status: "success",
        });
      },
      () => {
        finishInspectorRequest(requestId, {
          view: "sessions",
          userId,
          userLabel,
          status: "error",
        });
      },
    );
  };
  const closeInspector = useCallback(() => {
    inspectorRequest.current += 1;
    setInspector(null);
  }, []);
  const retryInspector = () => {
    if (inspector === null) return;
    if (inspector.view === "detail")
      openDetail(inspector.userId, inspector.userLabel);
    else if (inspector.view === "access")
      openEffectiveAccess(inspector.userId, inspector.userLabel);
    else openSessions(inspector.userId, inspector.userLabel);
  };
  return (
    <UsersPage
      {...props}
      state={submitting ? { kind: "submitting" } : state}
      access={access}
      detail={detail}
      sessions={sessions}
      inspector={inspector}
      onCloseInspector={closeInspector}
      onRetryInspector={retryInspector}
      canManage={canManage}
      canManageScopes={canManageScopes}
      roleCatalogue={
        roleCatalogue.kind === "success" ? roleCatalogue.value : []
      }
      scopeCatalogue={
        scopeCatalogue.kind === "success" ? scopeCatalogue.value : []
      }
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
      onPreview={openEffectiveAccess}
      onOpenDetail={openDetail}
      onListSessions={openSessions}
      onRevoke={(id) => {
        void mutate(() => revokeUserSessions(props.locale, id));
      }}
    />
  );
}

export default UsersRuntimePage;
