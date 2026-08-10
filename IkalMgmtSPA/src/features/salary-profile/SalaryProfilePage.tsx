import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import type { SalaryProfileState } from "./model";

export function SalaryProfilePage({
  employeeId,
  locale,
  scope,
  state = { kind: "contract-unavailable" },
}: {
  readonly employeeId: string;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: SalaryProfileState;
}) {
  const ar = locale === "ar";
  void scope;
  return (
    <section className="salary-profile-page" aria-labelledby="salary-title">
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "الموارد البشرية", "الموظفون", "الراتب"]
            : ["Home", "HR", "Employees", "Salary"]
        }
        title={ar ? "ملف الراتب" : "Salary Profile"}
      />
      <h1 id="salary-title">{ar ? "ملف الراتب" : "Salary Profile"}</h1>
      <bdi dir="auto">{employeeId}</bdi>
      <div className="salary-profile-layout">
        <section
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          className="salary-profile-state"
          role={isErrorState(state.kind) ? "alert" : "status"}
        >
          <h2>{message(state.kind, ar)}</h2>
          <p>
            {ar
              ? "الرواتب مؤجلة لما بعد الإطلاق الأولي. لا توجد عقود أو صلاحيات معتمدة، ولذلك لا تُعرض أي بيانات راتب."
              : "Payroll is deferred until post-MVP. No contracts or permissions are approved, so no salary data is displayed."}
          </p>
        </section>
        <aside aria-label={ar ? "حالة التفعيل" : "Activation status"}>
          <h2>{ar ? "حدود الوحدة" : "Module boundary"}</h2>
          <p>{ar ? "ما بعد الإطلاق الأولي" : "Post-MVP"}</p>
        </aside>
      </div>
    </section>
  );
}

function message(kind: SalaryProfileState["kind"], ar: boolean): string {
  const messages = {
    loading: ["جارٍ التحقق من العقد", "Checking the contract"],
    empty: ["لا توجد بيانات راتب", "No salary data"],
    "filtered-empty": ["لا توجد نتائج مطابقة", "No matching salary data"],
    disabled: ["الوحدة غير مفعلة", "The module is disabled"],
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
      "ملف الراتب مؤجل لما بعد الإطلاق الأولي",
      "Salary Profile is deferred until after MVP",
    ],
    success: ["الوحدة غير مفعلة", "The module is not activated"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function isErrorState(kind: SalaryProfileState["kind"]): boolean {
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

export default SalaryProfilePage;
