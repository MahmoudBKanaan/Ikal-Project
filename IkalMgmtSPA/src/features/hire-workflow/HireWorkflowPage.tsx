import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import type { HireWorkflowState } from "./model";

export function HireWorkflowPage({
  locale,
  scope,
  state = { kind: "contract-unavailable" },
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: HireWorkflowState;
}) {
  const ar = locale === "ar";
  void scope;
  return (
    <section className="hire-workflow-page" aria-labelledby="hire-title">
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "الموارد البشرية", "التوظيف"]
            : ["Home", "HR", "Hire"]
        }
        title={ar ? "مسار التوظيف" : "Hire Workflow"}
      />
      <h1 id="hire-title">{ar ? "مسار التوظيف" : "Hire Workflow"}</h1>
      <div className="hire-workflow-layout">
        <section
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          className="hire-workflow-state"
          role={isError(state.kind) ? "alert" : "status"}
        >
          <h2>{message(state.kind, ar)}</h2>
          <p>
            {ar
              ? "إنشاء سجل الموظف متاح في الخلفية، لكن مسار القبول والمستندات والحساب والنطاق والموافقات والتفعيل غير مترابط بعقد معتمد."
              : "Employee-record creation exists, but application acceptance, documents, account/scope provisioning, approvals, and activation are not connected by an approved workflow contract."}
          </p>
        </section>
        <aside aria-label={ar ? "حالة العقد" : "Contract status"}>
          <h2>{ar ? "حدود التفعيل" : "Activation boundary"}</h2>
          <p>{ar ? "العقد جزئي" : "Partial contract"}</p>
        </aside>
      </div>
    </section>
  );
}

function message(kind: HireWorkflowState["kind"], ar: boolean): string {
  const messages = {
    loading: ["جارٍ التحقق من المسار", "Checking the workflow"],
    empty: ["لا توجد عملية توظيف", "No hire workflow"],
    "filtered-empty": ["لا توجد نتائج مطابقة", "No matching hire workflow"],
    disabled: ["المسار غير مفعّل", "The workflow is disabled"],
    "permission-limited": ["الوصول غير متاح", "Access is unavailable"],
    "not-found": ["الصفحة غير متاحة", "Page unavailable"],
    validation: ["تعذر التحقق من الطلب", "The request could not be validated"],
    conflict: ["تغيرت البيانات على الخادم", "The server data has changed"],
    "stale-version": ["البيانات المعروضة قديمة", "The displayed data is stale"],
    "rate-limited": ["طلبات كثيرة جدًا", "Too many requests"],
    "integration-error": ["الخدمة غير متاحة", "The service is unavailable"],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    submitting: ["جارٍ إرسال الطلب", "Submitting request"],
    "contract-unavailable": [
      "مسار التوظيف غير مكتمل",
      "Hire Workflow is incomplete",
    ],
    success: ["المسار غير مفعّل", "The workflow is not activated"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function isError(kind: HireWorkflowState["kind"]): boolean {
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

export default HireWorkflowPage;
