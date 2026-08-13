import type { CurrentScope } from "@shared/scope/current-scope";
import { useBackendResource } from "@shared/api/use-backend-resource";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useState } from "react";
import {
  assignRolePermission,
  loadPermissions,
  loadRoleDetail,
  loadRoles,
  removeRolePermission,
} from "./api";
import type { RoleDetail, PermissionCatalogueItem, RolesState } from "./model";
import { RolesPage } from "./RolesPage";

export function RolesRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [generation, setGeneration] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const [detail, setDetail] = useState<RoleDetail | null>(null);
  const [permissions, setPermissions] = useState<
    readonly PermissionCatalogueItem[]
  >([]);
  const result = useBackendResource(
    JSON.stringify([props.locale, props.scope, generation]),
    async (signal) => {
      const [r, p] = await Promise.all([
        loadRoles(props.locale, signal),
        loadPermissions(props.locale, signal),
      ]);
      setPermissions(p);
      return r;
    },
  );
  const state: RolesState =
    result.kind === "success"
      ? result.value.length === 0
        ? { kind: "empty" }
        : { kind: "success", roles: result.value }
      : result;
  const mutate = async (fn: () => Promise<RoleDetail>) => {
    if (submitting) return;
    setSubmitting(true);
    try {
      setDetail(await fn());
      setGeneration((v) => v + 1);
    } finally {
      setSubmitting(false);
    }
  };
  return (
    <RolesPage
      {...props}
      state={submitting ? { kind: "submitting" } : state}
      detail={detail}
      permissions={permissions}
      mayManage={
        props.session?.effectivePermissions.includes("security.role.manage") ??
        false
      }
      onSelect={(id) => {
        void loadRoleDetail(props.locale, id).then(setDetail);
      }}
      onAssign={(r, p) => {
        void mutate(() => assignRolePermission(props.locale, r, p));
      }}
      onRemove={(r, p) => {
        void mutate(() => removeRolePermission(props.locale, r, p));
      }}
    />
  );
}

export default RolesRuntimePage;
