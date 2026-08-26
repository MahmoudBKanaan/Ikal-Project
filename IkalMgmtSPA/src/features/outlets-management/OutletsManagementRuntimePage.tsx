import { useState } from "react";
import type { CurrentScope } from "@shared/scope/current-scope";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { runtimeFailureKind } from "@shared/api/runtime-failure";
import {
  activateManagedOutlet,
  createManagedOutlet,
  createServiceArea,
  deactivateManagedOutlet,
  deleteServiceArea,
  loadManagedOutlets,
  saveOutletHours,
  updateManagedOutlet,
  type OutletWriteRequest,
} from "./api";
import { OutletsManagementPage } from "./OutletsManagementPage";
import type { OutletsManagementState } from "./model";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";

export function OutletsManagementRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [generation, setGeneration] = useState(0);
  const [mutation, setMutation] = useState<OutletsManagementState | null>(null);
  const companyId = props.scope.company?.id ?? "";
  const result = useBackendResource(
    JSON.stringify([props.locale, props.scope, generation]),
    (signal) =>
      loadManagedOutlets(
        props.locale,
        companyId,
        {
          ...(props.scope.brand ? { brandId: props.scope.brand.id } : {}),
          ...(props.scope.legalEntity
            ? { legalEntityId: props.scope.legalEntity.id }
            : {}),
        },
        signal,
      ),
  );
  const loaded: OutletsManagementState =
    companyId === ""
      ? { kind: "validation" }
      : result.kind === "success"
        ? result.value.length === 0
          ? { kind: "empty" }
          : { kind: "success", outlets: result.value }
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
    <OutletsManagementPage
      {...props}
      canManage={sessionHasPermission(props.session, Permission.OutletManage)}
      onActivate={(id) => mutate(() => activateManagedOutlet(props.locale, id))}
      onCreate={(request: OutletWriteRequest) =>
        mutate(() =>
          createManagedOutlet(props.locale, {
            ...request,
            ikalCompanyId: companyId,
          }),
        )
      }
      onCreateServiceArea={(id, request) =>
        mutate(() => createServiceArea(props.locale, id, request))
      }
      onDeactivate={(id, reason) =>
        mutate(() => deactivateManagedOutlet(props.locale, id, reason))
      }
      onDeleteServiceArea={(outletId, areaId) =>
        mutate(() => deleteServiceArea(props.locale, outletId, areaId))
      }
      onSaveHours={(id, weekly, exceptions) =>
        mutate(() =>
          saveOutletHours(props.locale, id, {
            weekly: weekly.map((day) => ({
              ...day,
              openTime: day.closed ? null : day.openTime,
              closeTime: day.closed ? null : day.closeTime,
            })),
            exceptions: exceptions.map((exception) => ({
              ...exception,
              openTime: exception.closed ? null : exception.openTime,
              closeTime: exception.closed ? null : exception.closeTime,
            })),
          }),
        )
      }
      onUpdate={(id, request) =>
        mutate(() => updateManagedOutlet(props.locale, id, request))
      }
      state={mutation ?? loaded}
    />
  );
}

export default OutletsManagementRuntimePage;
