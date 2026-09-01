import { useMemo, useRef, useState } from "react";
import { useNavigate } from "react-router-dom";
import type { CurrentScope } from "@shared/scope/current-scope";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { normalizePermissionSet } from "@shared/permissions/permission-set";
import {
  acceptOnboardingApplication,
  createOnboardingCase,
  executeOnboardingAction,
  loadOnboardingCase,
  loadOnboardingCases,
  orchestrateOnboardingEmployee,
} from "./api";
import { HireWorkflowPage } from "./HireWorkflowPage";
import {
  actionIsExecutable,
  hireWorkflowAccess,
  hireWorkflowQueryKey,
  type HireCase,
  type HireWorkflowState,
} from "./model";

export function HireWorkflowRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
  readonly view?: "queue" | "create" | "detail";
  readonly onboardingId?: string | null;
  readonly underDevelopment?: boolean;
}) {
  const underDevelopment = props.underDevelopment ?? true;
  const view = props.view ?? "queue";
  const onboardingId = props.onboardingId ?? null;
  const navigate = useNavigate();
  const permissions = useMemo(
    () => normalizePermissionSet(props.session?.effectivePermissions ?? []),
    [props.session],
  );
  const access = hireWorkflowAccess(permissions);
  const [generation, setGeneration] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const [orchestration, setOrchestration] =
    useState<Extract<HireWorkflowState, { kind: "detail" }>["orchestration"]>(
      null,
    );
  const actionKeys = useRef(new Map<string, string>());
  const accessSignature = JSON.stringify({
    userId: props.session?.userId ?? null,
    status: props.session?.status ?? null,
    permissions: [...permissions].sort(),
    scopes: props.session?.resolvedScopes ?? [],
  });
  const resourceKey = JSON.stringify([
    ...hireWorkflowQueryKey(props.scope, view, onboardingId, accessSignature),
    generation,
  ]);
  const result = useBackendResource(resourceKey, async (signal) => {
    if (underDevelopment || !access.mayEnter || view === "create") return null;
    if (view === "detail") {
      if (onboardingId === null) return null;
      return loadOnboardingCase(props.locale, onboardingId, signal);
    }
    return loadOnboardingCases(props.locale, signal);
  });

  const state: HireWorkflowState = !access.mayEnter
    ? { kind: "permission-limited" }
    : submitting
      ? { kind: "submitting" }
      : view === "create"
        ? { kind: "create" }
        : result.kind === "success" && result.value !== null
          ? view === "detail" && !isHireCaseList(result.value)
            ? { kind: "detail", item: result.value, orchestration }
            : isHireCaseList(result.value)
              ? { kind: "queue", cases: result.value }
              : { kind: "not-found" }
          : result.kind === "success" || result.kind === "not-found"
            ? { kind: "not-found" }
            : { kind: result.kind };

  const stableKey = (operation: string) => {
    const existing = actionKeys.current.get(operation);
    if (existing !== undefined) return existing;
    const created = crypto.randomUUID();
    actionKeys.current.set(operation, created);
    return created;
  };
  const completeOperation = (operation: string) => {
    actionKeys.current.delete(operation);
    setGeneration((value) => value + 1);
  };

  return (
    <HireWorkflowPage
      access={access}
      underDevelopment={underDevelopment}
      locale={props.locale}
      scope={props.scope}
      state={state}
      onCreateCase={async (input) => {
        const operation = "create-case";
        setSubmitting(true);
        try {
          const created = await createOnboardingCase(
            props.locale,
            input,
            stableKey(operation),
          );
          actionKeys.current.delete(operation);
          void navigate(`/hr/onboarding/${created.id}`);
        } finally {
          setSubmitting(false);
        }
      }}
      onEmployeeOrchestration={async (item, command) => {
        if (!actionIsExecutable(item, "CREATE_EMPLOYEE", permissions)) return;
        const operation = `${item.id}:CREATE_EMPLOYEE`;
        setSubmitting(true);
        try {
          const response = await orchestrateOnboardingEmployee(
            props.locale,
            item.id,
            command,
            stableKey(operation),
          );
          setOrchestration(response.employeeCreation);
          if (!response.employeeCreation.recoverable)
            completeOperation(operation);
          else setGeneration((value) => value + 1);
        } finally {
          setSubmitting(false);
        }
      }}
      onRunAction={async (item, action) => {
        if (!actionIsExecutable(item, action, permissions)) return;
        const operation = `${item.id}:${action}`;
        setSubmitting(true);
        try {
          if (action === "ACCEPT_APPLICATION") {
            await acceptOnboardingApplication(
              props.locale,
              item.id,
              stableKey(operation),
            );
          } else if (action !== "CREATE_EMPLOYEE") {
            await executeOnboardingAction(
              props.locale,
              item.id,
              action,
              stableKey(operation),
            );
          }
          completeOperation(operation);
        } finally {
          setSubmitting(false);
        }
      }}
    />
  );
}

export default HireWorkflowRuntimePage;

function isHireCaseList(
  value: HireCase | readonly HireCase[],
): value is readonly HireCase[] {
  return Array.isArray(value);
}
