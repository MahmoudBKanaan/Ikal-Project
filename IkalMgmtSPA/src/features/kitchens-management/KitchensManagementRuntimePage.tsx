import { useState } from "react";
import type { CurrentScope } from "@shared/scope/current-scope";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { runtimeFailureKind } from "@shared/api/runtime-failure";
import {
  activateManagedKitchen,
  createKitchenStation,
  createManagedKitchen,
  deactivateManagedKitchen,
  loadManagedKitchens,
  type KitchenWriteRequest,
} from "./api";
import { KitchensManagementPage } from "./KitchensManagementPage";
import type { KitchensManagementState } from "./model";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";

export function KitchensManagementRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [generation, setGeneration] = useState(0);
  const [mutation, setMutation] = useState<KitchensManagementState | null>(
    null,
  );
  const companyId = props.scope.company?.id ?? "";
  const result = useBackendResource(
    JSON.stringify([props.locale, props.scope, generation]),
    (signal) =>
      loadManagedKitchens(
        props.locale,
        companyId,
        props.scope.outlet?.id,
        signal,
      ),
  );
  const loaded: KitchensManagementState =
    companyId === ""
      ? { kind: "validation" }
      : result.kind === "success"
        ? result.value.length === 0
          ? { kind: "empty" }
          : { kind: "success", kitchens: result.value }
        : result;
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
    <KitchensManagementPage
      {...props}
      canManage={sessionHasPermission(props.session, Permission.KitchenManage)}
      onActivate={(id) =>
        mutate(() => activateManagedKitchen(props.locale, id))
      }
      onCreate={(request: KitchenWriteRequest) =>
        mutate(() =>
          createManagedKitchen(props.locale, {
            ...request,
            ikalCompanyId: companyId,
          }),
        )
      }
      onCreateStation={(kitchenId, request) =>
        mutate(() => createKitchenStation(props.locale, kitchenId, request))
      }
      onDeactivate={(id, reason) =>
        mutate(() => deactivateManagedKitchen(props.locale, id, reason))
      }
      state={mutation ?? loaded}
    />
  );
}

export default KitchensManagementRuntimePage;
