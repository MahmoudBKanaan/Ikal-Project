import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import type { TerminationWorkflowState } from "./model";

export function TerminationWorkflowPage({
  employeeId,
  locale,
  scope,
  state = { kind: "contract-unavailable" },
}: {
  readonly employeeId: string;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: TerminationWorkflowState;
}) {
  const ar = locale === "ar";
  void scope;

  return (
    <section
      aria-labelledby="termination-workflow-title"
      className="termination-workflow-page"
    >
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "الموارد البشرية", "إنهاء الخدمة"]
            : ["Home", "HR", "Termination"]
        }
        title={ar ? "مسار إنهاء الخدمة" : "Termination Workflow"}
      />
      <h1 id="termination-workflow-title">
        {ar ? "مسار إنهاء الخدمة" : "Termination Workflow"}
      </h1>
      <div className="termination-workflow-layout">
        <div
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          aria-live="polite"
          className="termination-workflow-state"
          role={isError(state.kind) ? "alert" : "status"}
        >
          <h2>{message(state.kind, ar)}</h2>
          <p>
            {ar
              ? "صلاحية إنهاء الخدمة وعقد الموافقات وتعطيل الوصول لم تُعتمد في الواجهة الخلفية. لا يمكن تنفيذ أي إجراء من المتصفح."
              : "The termination permission, approval contract, and coordinated access-disable operation are not approved by the backend. No browser action is available."}
          </p>
        </div>
        <aside
          aria-label={ar ? "سياق الموظف" : "Employee context"}
          className="termination-workflow-context"
        >
          <h2>{ar ? "سياق الطلب" : "Request context"}</h2>
          <p>
            {ar ? "معرّف الموظف:" : "Employee ID:"}{" "}
            <bdi className="bidi-identifier">{employeeId}</bdi>
          </p>
          <p>
            {ar
              ? "تُعرض الأوقات المعتمدة من الخادم بتوقيت الرياض عند توفر العقد."
              : "Server-provided instants will use Asia/Riyadh when the contract becomes available."}
          </p>
        </aside>
      </div>
    </section>
  );
}

function message(kind: TerminationWorkflowState["kind"], ar: boolean): string {
  const messages = {
    loading: ["جارٍ التحقق من المسار", "Checking the workflow"],
    empty: ["لا توجد عملية إنهاء خدمة", "No termination workflow"],
    "filtered-empty": ["لا توجد نتائج مطابقة", "No matching workflow"],
    "permission-limited": ["الوصول غير متاح", "Access is unavailable"],
    "not-found": ["الصفحة غير متاحة", "Page unavailable"],
    validation: ["تعذر التحقق من الطلب", "The request could not be validated"],
    conflict: ["تغيرت البيانات على الخادم", "The server data has changed"],
    "stale-version": ["البيانات المعروضة قديمة", "The displayed data is stale"],
    "rate-limited": ["طلبات كثيرة جدًا", "Too many requests"],
    "integration-error": ["الخدمة غير متاحة", "The service is unavailable"],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: ["المسار غير مفعّل", "The workflow is disabled"],
    submitting: ["جارٍ إرسال الطلب", "Submitting request"],
    "contract-unavailable": [
      "مسار إنهاء الخدمة غير مكتمل",
      "Termination Workflow is incomplete",
    ],
    success: ["المسار غير مفعّل", "The workflow is not activated"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function isError(kind: TerminationWorkflowState["kind"]): boolean {
  return [
    "not-found",
    "validation",
    "conflict",
    "stale-version",
    "rate-limited",
    "integration-error",
    "offline",
  ].includes(kind);
}

export default TerminationWorkflowPage;
