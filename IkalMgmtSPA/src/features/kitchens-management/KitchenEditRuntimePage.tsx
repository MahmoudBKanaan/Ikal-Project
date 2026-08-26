import { useState } from "react";
import { useNavigate } from "react-router-dom";
import type { CurrentScope } from "@shared/scope/current-scope";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { runtimeFailureKind } from "@shared/api/runtime-failure";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";
import {
  loadManagedKitchen,
  updateManagedKitchen,
  type KitchenWriteRequest,
} from "./api";
import { KitchenEditPage } from "./KitchenEditPage";
import type { KitchenEditState } from "./model";

export function KitchenEditRuntimePage(props: {
  readonly kitchenId: string;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const navigate = useNavigate();
  const [mutationKind, setMutationKind] = useState<Exclude<
    KitchenEditState["kind"],
    "success"
  > | null>(null);
  const result = useBackendResource(
    JSON.stringify([props.locale, props.kitchenId]),
    (signal) => loadManagedKitchen(props.locale, props.kitchenId, signal),
  );
  const state: KitchenEditState =
    result.kind === "success"
      ? { kind: "success", kitchen: result.value }
      : result;

  return (
    <KitchenEditPage
      {...props}
      canManage={sessionHasPermission(props.session, Permission.KitchenManage)}
      mutationKind={mutationKind}
      onUpdate={async (request: KitchenWriteRequest) => {
        if (mutationKind === "submitting") return;
        setMutationKind("submitting");
        try {
          await updateManagedKitchen(props.locale, props.kitchenId, request);
          await navigate("/brands/kitchens");
        } catch (error: unknown) {
          setMutationKind(runtimeFailureKind(error));
        }
      }}
      state={state}
    />
  );
}

export default KitchenEditRuntimePage;
