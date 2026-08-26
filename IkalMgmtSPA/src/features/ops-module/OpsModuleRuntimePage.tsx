import { useState } from "react";
import type { CurrentScope } from "@shared/scope/current-scope";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { opsModules, type OpsModuleId } from "./catalog";
import {
  createOpsRecord,
  loadOpsExtraList,
  loadOpsRecords,
  runOpsAction,
} from "./api";
import { sessionHasPermission } from "@shared/permissions/permission-set";
import { Permission } from "@shared/permissions/permission-catalogue";
import { OpsModulePage } from "./OpsModulePage";
import type { OpsModuleState } from "./model";
import { mayUseTemporaryOpsScaffold } from "./scaffold-policy";

interface OpsModuleRuntimeProps {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
  readonly moduleId: OpsModuleId;
}

export function OpsModuleRuntimePage(props: OpsModuleRuntimeProps) {
  if (!mayUseTemporaryOpsScaffold(props.moduleId)) {
    throw new Error("Dedicated IFM domains cannot use OpsModulePage");
  }
  return <TemporaryOpsModuleRuntimePage {...props} />;
}

function TemporaryOpsModuleRuntimePage(props: OpsModuleRuntimeProps) {
  const module = opsModules[props.moduleId];
  const [generation, setGeneration] = useState(0);
  const [mutation, setMutation] = useState<OpsModuleState | null>(null);
  const result = useBackendResource(
    JSON.stringify([props.locale, props.moduleId, props.scope, generation]),
    async (signal) => {
      const extras = await Promise.all(
        (module.extraLists ?? []).map(async (list) => ({
          titleEn: list.titleEn,
          titleAr: list.titleAr,
          records: await loadOpsExtraList(
            props.locale,
            list.path,
            signal,
          ).catch(() => []),
        })),
      );
      return {
        records: await loadOpsRecords(props.locale, module, signal),
        extras,
      };
    },
  );
  const loaded: OpsModuleState =
    result.kind === "success"
      ? result.value.records.length === 0
        ? { kind: "empty" }
        : {
            kind: "success",
            records: result.value.records,
            extras: result.value.extras,
          }
      : result.kind === "loading"
        ? { kind: "loading" }
        : { kind: "error" };
  const state = mutation ?? loaded;
  const mutate = async (operation: () => Promise<unknown>) => {
    if (mutation?.kind === "submitting") return;
    setMutation({ kind: "submitting" });
    try {
      await operation();
      setMutation(null);
      setGeneration((value) => value + 1);
    } catch {
      setMutation({ kind: "error" });
    }
  };
  return (
    <OpsModulePage
      canApprove={
        props.moduleId === "payroll" &&
        sessionHasPermission(props.session, Permission.PayrollApprove)
      }
      canManage={sessionHasPermission(props.session, module.permission)}
      locale={props.locale}
      module={module}
      onAction={(id, action, reason) =>
        mutate(() => runOpsAction(props.locale, module, id, action, reason))
      }
      onCreate={(request, path) =>
        mutate(() => createOpsRecord(props.locale, module, request, path))
      }
      state={state}
    />
  );
}

export default OpsModuleRuntimePage;
