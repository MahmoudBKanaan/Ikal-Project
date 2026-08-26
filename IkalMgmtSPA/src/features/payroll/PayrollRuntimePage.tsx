import { useState } from "react";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";
import type { CurrentScope } from "@shared/scope/current-scope";
import { requestConfirmation } from "@shared/ui/confirmation-flow";
import {
  approveAdvance,
  calculateEos,
  createAdvance,
  createPayrollRun,
  loadAdvances,
  loadEos,
  loadPayrollRun,
  loadPayrollRuns,
  loadSalaryProfiles,
  payrollAction,
  previewEos,
  saveSalaryProfile,
} from "./api";
import type {
  EosCalculation,
  PayrollRun,
  PayrollView,
  SalaryProfile,
  Advance,
} from "./model";
import { payrollQueryKey } from "./model";
import { PayrollPage } from "./PayrollPage";

type Data =
  | readonly SalaryProfile[]
  | readonly PayrollRun[]
  | PayrollRun
  | readonly Advance[]
  | readonly EosCalculation[];
export function PayrollRuntimePage({
  locale,
  scope,
  session,
  view,
  employeeId = null,
  runId = null,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
  readonly view: PayrollView;
  readonly employeeId?: string | null;
  readonly runId?: string | null;
}) {
  const [revision, setRevision] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [preview, setPreview] = useState<EosCalculation | null>(null);
  const canRead = [
    Permission.PayrollRead,
    Permission.PayrollRunRead,
    Permission.PayrollSalaryProfileRead,
    Permission.PayrollManage,
    Permission.PayrollApprove,
  ].some((x) => sessionHasPermission(session, x));
  const canManage = sessionHasPermission(session, Permission.PayrollManage);
  const canApprove = sessionHasPermission(session, Permission.PayrollApprove);
  const resource = useBackendResource(
    JSON.stringify([
      ...payrollQueryKey(scope, view, runId ?? employeeId),
      revision,
      canRead,
    ]),
    (signal): Promise<Data> => {
      if (!canRead) return Promise.reject(new Error("permission-limited"));
      if (view === "salary")
        return loadSalaryProfiles(locale, signal).then((v) =>
          v.filter((x) => x.employeeId === employeeId),
        );
      if (view === "runs") return loadPayrollRuns(locale, signal);
      if (view === "run-detail")
        return loadPayrollRun(locale, runId ?? "", signal);
      if (view === "advances") return loadAdvances(locale, signal);
      return loadEos(locale, signal);
    },
  );
  if (!canRead)
    return (
      <p role="alert">
        {locale === "ar"
          ? "تتطلب الصفحة صلاحية قراءة الرواتب."
          : "Payroll read permission is required."}
      </p>
    );
  if (resource.kind !== "success")
    return (
      <p role={resource.kind === "loading" ? "status" : "alert"}>
        {resource.kind === "loading"
          ? locale === "ar"
            ? "جارٍ تحميل الرواتب"
            : "Loading payroll"
          : locale === "ar"
            ? "تعذر تحميل الرواتب"
            : "Payroll could not be loaded"}
      </p>
    );
  const run = async (
    title: string,
    consequence: string,
    action: () => Promise<unknown>,
    refresh = true,
  ) => {
    const ok = await requestConfirmation({
      title,
      consequence,
      scope: scope.legalEntity?.label ?? scope.company?.label ?? "Payroll",
    });
    if (!ok) return;
    setSubmitting(true);
    setError(null);
    try {
      await action();
      if (refresh) setRevision((x) => x + 1);
    } catch {
      setError(
        locale === "ar"
          ? "تعذر تنفيذ عملية الرواتب. راجع الحالة الحالية ولا تكرر العملية تلقائياً."
          : "Payroll operation failed. Review current state; the mutation was not retried.",
      );
    } finally {
      setSubmitting(false);
    }
  };
  const displayed: Data =
    view === "eos" && preview !== null
      ? Object.freeze([
          preview,
          ...(resource.value as readonly EosCalculation[]),
        ])
      : resource.value;
  return (
    <>
      {error ? <p role="alert">{error}</p> : null}
      <PayrollPage
        locale={locale}
        view={view}
        data={displayed}
        employeeId={employeeId}
        canManage={canManage}
        canApprove={canApprove}
        actorId={session?.userId ?? null}
        submitting={submitting}
        onCreateSalary={(input) =>
          run(
            "Create salary profile",
            "Create a future-dated salary profile. Active and ended profiles remain immutable.",
            () =>
              saveSalaryProfile(locale, {
                ...input,
                effectiveTo:
                  input["effectiveTo"] === ""
                    ? undefined
                    : input["effectiveTo"],
              }),
          )
        }
        onCreateRun={(input) =>
          run(
            "Create payroll run",
            "Create a controlled draft for the selected legal entity and period.",
            () =>
              createPayrollRun(locale, {
                ...input,
                legalEntityId:
                  input["legalEntityId"] === ""
                    ? scope.legalEntity?.id
                    : input["legalEntityId"],
              }),
          )
        }
        onRunAction={(id, action) =>
          run(
            `${action} payroll run`,
            action === "post"
              ? "Create and post an immutable accounting source journal. Corrections require reversal and a replacement run."
              : "Apply the next maker-checker payroll transition using backend totals.",
            () => payrollAction(locale, id, action),
          )
        }
        onCreateAdvance={(input) =>
          run(
            "Request salary advance",
            "Create a pending advance. It cannot enter payroll until a different checker approves it.",
            () =>
              createAdvance(locale, {
                ...input,
                repaymentMonths: Number(input["repaymentMonths"]),
              }),
          )
        }
        onApproveAdvance={(id) =>
          run(
            "Approve salary advance",
            "Approve repayment deductions for future payroll runs. The requester cannot approve.",
            () => approveAdvance(locale, id),
          )
        }
        onCalculateEos={(id, end, save) =>
          run(
            save ? "Save EOS calculation" : "Preview EOS simulation",
            save
              ? "Persist this reviewed simulation snapshot. It remains subject to legal review."
              : "Calculate a non-binding server simulation.",
            async () => {
              const value = save
                ? await calculateEos(locale, id, end)
                : await previewEos(locale, id, end);
              setPreview(value);
            },
            save,
          )
        }
      />
    </>
  );
}
export default PayrollRuntimePage;
