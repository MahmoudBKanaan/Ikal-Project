import { useState } from "react";
import { useLocation, useNavigate } from "react-router-dom";
import type { CurrentScope } from "@shared/scope/current-scope";
import { useBackendResource } from "@shared/api/use-backend-resource";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { queryClient } from "@shared/api/server-state";
import { notifyAccessChanged } from "@shared/auth/access-events";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  normalizePermissionSet,
  sessionHasPermission,
} from "@shared/permissions/permission-set";
import { resolveRoute, roleIdFromPath } from "@routes/route-config";
import {
  activateRole,
  assignRolePermission,
  createRole,
  deactivateRole,
  loadPermissions,
  loadRoleDetail,
  loadRoles,
  removeRolePermission,
  updateRole,
  type CreateRoleRequest,
  type UpdateRoleRequest,
} from "./api";
import {
  rolesAccess,
  type PermissionCatalogueItem,
  type RoleDetail,
  type RolesState,
} from "./model";
import { RolesPage } from "./RolesPage";
import { RoleWorkspace } from "./RoleWorkspace";
import { reconcileAfterRoleChange } from "./session-refresh";

export function RolesRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const location = useLocation();
  const navigate = useNavigate();
  const route = resolveRoute(location.pathname);
  const roleId = roleIdFromPath(location.pathname);
  const mode =
    route === "roles-create"
      ? "create"
      : route === "roles-editor"
        ? "edit"
        : route === "roles-detail"
          ? "detail"
          : "list";
  const [generation, setGeneration] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const access = rolesAccess(
    normalizePermissionSet(props.session?.effectivePermissions ?? []),
  );
  const companyId =
    props.session?.ikalCompanyId ?? props.scope.company?.id ?? null;
  const retainedRoleKey = JSON.stringify([
    props.locale,
    props.scope,
    roleId,
    mode,
  ]);
  const retainedCatalogueKey = JSON.stringify([
    props.locale,
    props.scope,
    mode,
  ]);
  const [retainedRole, setRetainedRole] = useState<{
    readonly key: string;
    readonly value: RoleDetail | null;
  } | null>(null);
  const [retainedCatalogue, setRetainedCatalogue] = useState<{
    readonly key: string;
    readonly value: readonly PermissionCatalogueItem[];
  } | null>(null);
  const list = useBackendResource(
    JSON.stringify([
      props.locale,
      props.scope,
      generation,
      mode,
      access.mayRead,
    ]),
    (signal) =>
      mode === "list" && access.mayRead
        ? loadRoles(props.locale, signal)
        : Promise.resolve([]),
  );
  const detail = useBackendResource(
    JSON.stringify([props.locale, roleId, generation, mode, access.mayRead]),
    (signal) =>
      roleId !== null &&
      (mode === "detail" || mode === "edit") &&
      access.mayRead
        ? loadRoleDetail(props.locale, roleId, signal)
        : Promise.resolve(null),
    (value) => {
      setRetainedRole({ key: retainedRoleKey, value });
    },
  );
  const catalogue = useBackendResource(
    JSON.stringify([
      props.locale,
      generation,
      mode,
      access.mayReadPermissionCatalogue,
    ]),
    (signal) =>
      mode !== "list" && access.mayReadPermissionCatalogue
        ? loadPermissions(props.locale, signal)
        : Promise.resolve([]),
    (value) => {
      setRetainedCatalogue({ key: retainedCatalogueKey, value });
    },
  );
  const displayedRole =
    detail.kind === "success"
      ? detail.value
      : retainedRole?.key === retainedRoleKey
        ? retainedRole.value
        : null;
  const displayedCatalogue =
    catalogue.kind === "success"
      ? catalogue.value
      : retainedCatalogue?.key === retainedCatalogueKey
        ? retainedCatalogue.value
        : [];
  const listState: RolesState = !access.mayRead
    ? { kind: "permission-limited" }
    : submitting
      ? { kind: "submitting" }
      : list.kind === "success"
        ? list.value.length === 0
          ? { kind: "empty" }
          : { kind: "success", roles: list.value }
        : list;
  const workspaceState: RolesState["kind"] = !access.mayRead
    ? "permission-limited"
    : submitting && displayedRole === null
      ? "submitting"
      : mode === "create"
        ? companyId === null
          ? "validation"
          : "success"
        : detail.kind === "success"
          ? detail.value === null
            ? "not-found"
            : "success"
          : displayedRole !== null
            ? "success"
            : detail.kind;
  const mutate = async (action: () => Promise<unknown>) => {
    if (submitting) return;
    setSubmitting(true);
    try {
      await action();
      await reconcileAfterRoleChange(queryClient, props.scope, () => {
        notifyAccessChanged();
        return Promise.resolve();
      });
      setGeneration((value) => value + 1);
    } finally {
      setSubmitting(false);
    }
  };
  const mayManage = sessionHasPermission(
    props.session,
    Permission.SecurityRoleManage,
  );
  if (mode !== "list") {
    return (
      <RoleWorkspace
        companyId={companyId}
        locale={props.locale}
        mayManage={mayManage}
        mayReadCatalogue={access.mayReadPermissionCatalogue}
        mode={mode}
        onActivate={(id) => mutate(() => activateRole(props.locale, id))}
        onAssign={(role, permission) =>
          mutate(() => assignRolePermission(props.locale, role, permission))
        }
        onCreate={async (body: CreateRoleRequest) => {
          await mutate(async () => {
            const created = await createRole(props.locale, body);
            void navigate(`/security/roles/${created.id}`);
          });
        }}
        onDeactivate={(id) => mutate(() => deactivateRole(props.locale, id))}
        onRemove={(role, permission) =>
          mutate(() => removeRolePermission(props.locale, role, permission))
        }
        onUpdate={(id, body: UpdateRoleRequest) =>
          mutate(() => updateRole(props.locale, id, body))
        }
        permissions={displayedCatalogue}
        role={displayedRole}
        state={workspaceState}
        submitting={submitting}
      />
    );
  }
  return (
    <RolesPage
      locale={props.locale}
      mayManage={mayManage}
      onActivate={(id) => {
        void mutate(() => activateRole(props.locale, id));
      }}
      onDeactivate={(id) => {
        void mutate(() => deactivateRole(props.locale, id));
      }}
      scope={props.scope}
      state={listState}
    />
  );
}

export default RolesRuntimePage;
