import { useState } from "react";

import { useBackendResource } from "@shared/api/use-backend-resource";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";

import {
  activateCostCentre,
  activateDepartment,
  deactivateCostCentre,
  deactivateDepartment,
  loadCostCentres,
  loadDepartments,
} from "@features/organization/api";
import {
  loadCompanySettings,
  loadIntegrationConfiguration,
  loadIntegrationHealth,
  loadNotificationTemplates,
  loadSettingsSession,
  loadDevSeedManifest,
  loadRuntimeCapabilities,
  loadOutletKitchenPrinter,
  saveOutletKitchenPrinter,
  runDevControl,
  revokeAllCurrentUserSessions,
} from "./api";
import { SettingsPage } from "./SettingsPage";
import type { SettingsState } from "./model";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";

export function SettingsRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
  readonly onSessionRevoked: () => Promise<void>;
}) {
  const [submitting, setSubmitting] = useState(false);
  const [generation, setGeneration] = useState(0);
  const mayReadTemplates = sessionHasPermission(
    props.session,
    Permission.NotificationRead,
  );
  const mayReadDepartments = sessionHasPermission(
    props.session,
    Permission.OrganizationDepartmentRead,
  );
  const mayReadCostCentres = sessionHasPermission(
    props.session,
    Permission.AccountingCostCenterRead,
  );
  const mayReadIntegrations =
    sessionHasPermission(props.session, Permission.IntegrationRead) ||
    sessionHasPermission(props.session, Permission.IntegrationManage);
  const maySimulate = props.session?.devControlsAvailable === true;
  const outletId = props.scope.outlet?.id ?? null;
  const mayReadPrinter =
    outletId !== null &&
    (sessionHasPermission(props.session, Permission.ConfigRead) ||
      sessionHasPermission(props.session, Permission.ConfigManage) ||
      sessionHasPermission(props.session, Permission.KitchenManage));
  const mayManagePrinter =
    sessionHasPermission(props.session, Permission.ConfigManage) ||
    sessionHasPermission(props.session, Permission.KitchenManage);
  const result = useBackendResource(
    JSON.stringify([
      props.locale,
      props.scope,
      mayReadTemplates,
      mayReadDepartments,
      mayReadCostCentres,
      mayReadIntegrations,
      maySimulate,
      mayReadPrinter,
      generation,
    ]),
    async (signal) => {
      const [
        session,
        templates,
        company,
        capabilities,
        health,
        integrationConfiguration,
        departments,
        costCentres,
        devManifest,
        printer,
      ] = await Promise.all([
        loadSettingsSession(props.locale, signal),
        mayReadTemplates
          ? loadNotificationTemplates(props.locale, signal)
          : Promise.resolve([]),
        loadCompanySettings(props.locale, signal).catch(() => null),
        loadRuntimeCapabilities(props.locale, signal),
        mayReadIntegrations
          ? loadIntegrationHealth(props.locale, signal).catch(() => null)
          : Promise.resolve(null),
        mayReadIntegrations
          ? loadIntegrationConfiguration(props.locale, signal).catch(() => null)
          : Promise.resolve(null),
        mayReadDepartments
          ? loadDepartments(props.locale, signal)
          : Promise.resolve([]),
        mayReadCostCentres
          ? loadCostCentres(props.locale, signal)
          : Promise.resolve([]),
        maySimulate
          ? loadDevSeedManifest(props.locale, signal).catch(() => null)
          : Promise.resolve(null),
        mayReadPrinter && outletId !== null
          ? loadOutletKitchenPrinter(props.locale, outletId, signal)
          : Promise.resolve(null),
      ]);
      return {
        session,
        templates,
        company,
        capabilities,
        health,
        integrationConfiguration,
        departments,
        costCentres,
        devManifest,
        printer,
      };
    },
  );
  const state: SettingsState =
    result.kind === "success"
      ? { kind: "success" }
      : result.kind === "not-found"
        ? { kind: "integration-error" }
        : result;

  const mutate = async (fn: () => Promise<unknown>) => {
    if (submitting) return;
    setSubmitting(true);
    try {
      await fn();
      setGeneration((value) => value + 1);
    } finally {
      setSubmitting(false);
    }
  };

  const revokeAll = async () => {
    if (submitting) return;
    setSubmitting(true);
    try {
      await revokeAllCurrentUserSessions(props.locale);
      await props.onSessionRevoked();
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <SettingsPage
      locale={props.locale}
      company={result.kind === "success" ? result.value.company : null}
      capabilities={
        result.kind === "success" ? result.value.capabilities : null
      }
      health={result.kind === "success" ? result.value.health : null}
      integrationConfiguration={
        result.kind === "success" ? result.value.integrationConfiguration : null
      }
      notifications={result.kind === "success" ? result.value.templates : []}
      departments={result.kind === "success" ? result.value.departments : []}
      costCentres={result.kind === "success" ? result.value.costCentres : []}
      devManifest={result.kind === "success" ? result.value.devManifest : null}
      printer={result.kind === "success" ? result.value.printer : null}
      onSavePrinter={
        mayManagePrinter && outletId !== null
          ? (input) => {
              void mutate(() =>
                saveOutletKitchenPrinter(props.locale, outletId, input),
              );
            }
          : undefined
      }
      onDevAction={
        maySimulate
          ? (action) => {
              void mutate(() => runDevControl(props.locale, action));
            }
          : undefined
      }
      onActivateDepartment={
        sessionHasPermission(
          props.session,
          Permission.OrganizationDepartmentManage,
        )
          ? (id) => {
              void mutate(() => activateDepartment(props.locale, id));
            }
          : undefined
      }
      onDeactivateDepartment={
        sessionHasPermission(
          props.session,
          Permission.OrganizationDepartmentManage,
        )
          ? (id) => {
              void mutate(() => deactivateDepartment(props.locale, id));
            }
          : undefined
      }
      onActivateCostCentre={
        sessionHasPermission(
          props.session,
          Permission.AccountingCostCenterManage,
        )
          ? (id) => {
              void mutate(() => activateCostCentre(props.locale, id));
            }
          : undefined
      }
      onDeactivateCostCentre={
        sessionHasPermission(
          props.session,
          Permission.AccountingCostCenterManage,
        )
          ? (id) => {
              void mutate(() => deactivateCostCentre(props.locale, id));
            }
          : undefined
      }
      onRevokeAll={() => {
        void revokeAll();
      }}
      permissions={new Set(props.session?.effectivePermissions ?? [])}
      devControlsAvailable={maySimulate}
      scope={props.scope}
      session={result.kind === "success" ? result.value.session : null}
      state={submitting ? { kind: "submitting" } : state}
    />
  );
}

export default SettingsRuntimePage;
