import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import type { StorageLocationsState } from "./model";

export function StorageLocationsPage({
  locale,
  scope,
  state = { kind: "contract-unavailable" },
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: StorageLocationsState;
}) {
  const ar = locale === "ar";
  void scope;
  return (
    <section
      aria-labelledby="storage-locations-title"
      className="storage-locations-page"
    >
      <PageMeta
        breadcrumbs={
          ar ? ["الرئيسية", "مواقع التخزين"] : ["Home", "Storage Locations"]
        }
        title={ar ? "مواقع التخزين" : "Storage Locations"}
      />
      <h1 id="storage-locations-title">
        {ar ? "مواقع التخزين" : "Storage Locations"}
      </h1>
      <div className="storage-locations-layout">
        <section
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          className="storage-locations-state"
          role={isErrorState(state.kind) ? "alert" : "status"}
        >
          <h2>{message(state.kind, ar)}</h2>
          <p>
            {ar
              ? "إدارة مواقع التخزين مؤجلة لما بعد الإطلاق الأولي. لم تُعتمد بعد العقود أو الصلاحيات أو علاقات الفروع والمطابخ."
              : "Storage-location administration is deferred until post-MVP. Contracts, permissions, and outlet/kitchen relationships are not yet approved."}
          </p>
        </section>
        <aside
          aria-label={ar ? "حالة التفعيل" : "Activation status"}
          className="storage-locations-contract"
        >
          <h2>{ar ? "حدود الوحدة" : "Module boundary"}</h2>
          <dl>
            <div>
              <dt>{ar ? "الإصدار" : "Release"}</dt>
              <dd>{ar ? "ما بعد الإطلاق الأولي" : "Post-MVP"}</dd>
            </div>
            <div>
              <dt>{ar ? "العقد" : "Contract"}</dt>
              <dd>{ar ? "غير معتمد" : "Not approved"}</dd>
            </div>
          </dl>
        </aside>
      </div>
    </section>
  );
}

function message(kind: StorageLocationsState["kind"], ar: boolean): string {
  const messages = {
    loading: ["جارٍ التحقق من العقد", "Checking the contract"],
    empty: ["لا توجد مواقع تخزين", "No storage locations"],
    "filtered-empty": ["لا توجد نتائج مطابقة", "No matching locations"],
    disabled: ["الوحدة غير مفعلة", "The module is disabled"],
    "permission-limited": ["الوصول غير متاح", "Access is unavailable"],
    "not-found": ["الصفحة غير متاحة", "Page unavailable"],
    validation: ["تعذر التحقق من الطلب", "The request could not be validated"],
    conflict: ["تغيرت البيانات على الخادم", "The server data has changed"],
    "rate-limited": ["طلبات كثيرة جدًا", "Too many requests"],
    "integration-error": ["الخدمة غير متاحة", "The service is unavailable"],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    submitting: ["جارٍ إرسال الطلب", "Submitting request"],
    "contract-unavailable": [
      "مواقع التخزين مؤجلة لما بعد الإطلاق الأولي",
      "Storage Locations is deferred until after MVP",
    ],
    success: ["الوحدة غير مفعلة", "The module is not activated"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function isErrorState(kind: StorageLocationsState["kind"]): boolean {
  return [
    "not-found",
    "validation",
    "conflict",
    "rate-limited",
    "integration-error",
    "offline",
  ].includes(kind);
}

export default StorageLocationsPage;
