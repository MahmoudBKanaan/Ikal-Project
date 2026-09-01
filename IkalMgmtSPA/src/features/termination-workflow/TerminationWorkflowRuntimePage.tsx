import { useState } from "react";
import { useNavigate } from "react-router-dom";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useBackendResource } from "@shared/api/use-backend-resource";
import type { CurrentScope } from "@shared/scope/current-scope";
import {
  approveTermination,
  createTermination,
  executeTermination,
  loadEmployeeOptions,
  loadTermination,
  loadTerminations,
  type AccessTiming,
  type TerminationChecklistInput,
} from "./api";
import { TerminationWorkflowPage } from "./TerminationWorkflowPage";

export function TerminationWorkflowRuntimePage(props: {
  readonly view: "queue" | "create" | "detail";
  readonly terminationId: string | null;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const navigate = useNavigate();
  const [generation, setGeneration] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const resource = useBackendResource(
    JSON.stringify([
      props.view,
      props.terminationId,
      props.locale,
      props.scope,
      generation,
    ]),
    async (signal) => {
      if (props.view === "create")
        return {
          cases: [],
          employees: await loadEmployeeOptions(props.locale, signal),
        };
      if (props.view === "detail" && props.terminationId)
        return {
          cases: [
            await loadTermination(props.locale, props.terminationId, signal),
          ],
          employees: [],
        };
      return {
        cases: await loadTerminations(props.locale, signal),
        employees: [],
      };
    },
  );
  const mutate = async (action: () => Promise<unknown>) => {
    if (submitting) return;
    setSubmitting(true);
    setError(null);
    try {
      await action();
      setGeneration((value) => value + 1);
    } catch {
      setError(
        props.locale === "ar"
          ? "تعذر إكمال الإجراء"
          : "The action could not be completed",
      );
    } finally {
      setSubmitting(false);
    }
  };
  return (
    <TerminationWorkflowPage
      view={props.view}
      locale={props.locale}
      cases={resource.kind === "success" ? resource.value.cases : []}
      employees={resource.kind === "success" ? resource.value.employees : []}
      loading={resource.kind === "loading"}
      submitting={submitting}
      error={error}
      onApprove={(id) => mutate(() => approveTermination(props.locale, id))}
      onExecute={(id) => mutate(() => executeTermination(props.locale, id))}
      onSubmitCreate={(
        employeeId,
        reasonEn,
        reasonAr,
        effectiveAt,
        accessTiming: AccessTiming,
        checklist: TerminationChecklistInput,
      ) =>
        mutate(async () => {
          const created = await createTermination(props.locale, {
            employeeId,
            reasonEn,
            reasonAr,
            effectiveAt,
            accessTiming,
            checklist,
          });
          void navigate(`/hr/terminations/${created.id}`);
        })
      }
    />
  );
}

export default TerminationWorkflowRuntimePage;
