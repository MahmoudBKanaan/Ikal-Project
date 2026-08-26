import type { CurrentScope } from "@shared/scope/current-scope";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useState } from "react";
import { useBackendResource } from "@shared/api/use-backend-resource";
import {
  activateManagedBrand,
  createManagedBrand,
  deactivateManagedBrand,
  loadManagedBrands,
  updateManagedBrand,
  type BrandWriteRequest,
} from "./api";
import { BrandsManagementPage } from "./BrandsManagementPage";
import type { BrandsManagementState } from "./model";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";

export function BrandsManagementRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [generation, setGeneration] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const companyId = props.scope.company?.id ?? "";
  const result = useBackendResource(
    JSON.stringify([props.locale, props.scope, generation]),
    (signal) => loadManagedBrands(props.locale, companyId, signal),
  );
  const state: BrandsManagementState =
    companyId === ""
      ? { kind: "validation" }
      : result.kind === "success"
        ? result.value.length === 0
          ? { kind: "empty" }
          : { kind: "success", brands: result.value }
        : result;
  const mutate = async (operation: () => Promise<unknown>) => {
    if (submitting) return;
    setSubmitting(true);
    try {
      await operation();
      setGeneration((value) => value + 1);
    } finally {
      setSubmitting(false);
    }
  };
  return (
    <BrandsManagementPage
      {...props}
      canRead={sessionHasPermission(props.session, Permission.BrandRead)}
      canManage={sessionHasPermission(props.session, Permission.BrandManage)}
      onActivate={(id) => mutate(() => activateManagedBrand(props.locale, id))}
      onCreate={(request: BrandWriteRequest) =>
        mutate(() =>
          createManagedBrand(props.locale, {
            ...request,
            ikalCompanyId: companyId,
          }),
        )
      }
      onDeactivate={(id, reason) =>
        mutate(() => deactivateManagedBrand(props.locale, id, reason))
      }
      onUpdate={(id, request) =>
        mutate(() => updateManagedBrand(props.locale, id, request))
      }
      state={submitting ? { kind: "submitting" } : state}
    />
  );
}

export default BrandsManagementRuntimePage;
