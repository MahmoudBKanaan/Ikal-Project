import { useState } from "react";
import type { CurrentScope } from "@shared/scope/current-scope";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { runtimeFailureKind } from "@shared/api/runtime-failure";
import {
  activateManagedLegalEntity,
  createManagedLegalEntity,
  deactivateManagedLegalEntity,
  loadManagedLegalEntities,
  updateManagedLegalEntity,
  type LegalEntityWriteRequest,
} from "./api";
import { LegalEntitiesManagementPage } from "./LegalEntitiesManagementPage";
import type { LegalEntitiesManagementState } from "./model";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";

export function LegalEntitiesManagementRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [generation, setGeneration] = useState(0);
  const [mutation, setMutation] = useState<LegalEntitiesManagementState | null>(
    null,
  );
  const companyId = props.scope.company?.id ?? "";
  const result = useBackendResource(
    JSON.stringify([props.locale, props.scope, generation]),
    (signal) => loadManagedLegalEntities(props.locale, companyId, signal),
  );
  const loaded: LegalEntitiesManagementState =
    companyId === ""
      ? { kind: "validation" }
      : result.kind === "success"
        ? result.value.length === 0
          ? { kind: "empty" }
          : { kind: "success", entities: result.value }
        : result;
  const state = mutation ?? loaded;
  const mutate = async (operation: () => Promise<unknown>) => {
    if (mutation?.kind === "submitting") return;
    setMutation({ kind: "submitting" });
    try {
      await operation();
      setMutation(null);
      setGeneration((value) => value + 1);
    } catch (error: unknown) {
      setMutation({ kind: runtimeFailureKind(error) });
    }
  };
  return (
    <LegalEntitiesManagementPage
      {...props}
      canManage={sessionHasPermission(
        props.session,
        Permission.LegalEntityManage,
      )}
      canRead={sessionHasPermission(props.session, Permission.LegalEntityRead)}
      onActivate={(id) =>
        mutate(() => activateManagedLegalEntity(props.locale, id))
      }
      onCreate={(request: LegalEntityWriteRequest) =>
        mutate(() =>
          createManagedLegalEntity(props.locale, {
            ...request,
            ikalCompanyId: companyId,
          }),
        )
      }
      onDeactivate={(id, reason) =>
        mutate(() => deactivateManagedLegalEntity(props.locale, id, reason))
      }
      onUpdate={(id, request) =>
        mutate(() => updateManagedLegalEntity(props.locale, id, request))
      }
      state={state}
    />
  );
}

export default LegalEntitiesManagementRuntimePage;
