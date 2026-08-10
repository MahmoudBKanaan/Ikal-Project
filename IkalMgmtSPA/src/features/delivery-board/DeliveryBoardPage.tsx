import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import type { DeliveryBoardState } from "./model";

export function DeliveryBoardPage({
  locale,
  scope,
  state = { kind: "contract-unavailable" },
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: DeliveryBoardState;
}) {
  const ar = locale === "ar";
  void scope;
  return (
    <section
      aria-labelledby="delivery-board-title"
      className="delivery-board-page"
    >
      <PageMeta
        breadcrumbs={ar ? ["الرئيسية", "التوصيل"] : ["Home", "Delivery"]}
        title={ar ? "لوحة التوصيل" : "Delivery Board"}
      />
      <h1 id="delivery-board-title">
        {ar ? "لوحة التوصيل" : "Delivery Board"}
      </h1>
      <div className="delivery-board-layout">
        <section
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          className="delivery-board-state"
          role={isErrorState(state.kind) ? "alert" : "status"}
        >
          <h2>
            {state.kind === "success"
              ? ar
                ? "وحدة التوصيل غير مفعلة"
                : "The delivery module is not activated"
              : message(state.kind, ar)}
          </h2>
          <p>
            {ar
              ? "التوصيل مؤجل لما بعد الإطلاق الأولي. لا توجد بيانات أو إجراءات أو صلاحيات تشغيلية معتمدة."
              : "Delivery is deferred until post-MVP. No operational data, actions, or permissions are approved."}
          </p>
        </section>
        <aside
          aria-label={ar ? "حالة العقد" : "Contract status"}
          className="delivery-board-contract"
        >
          <h2>{ar ? "حالة التفعيل" : "Activation status"}</h2>
          <dl>
            <div>
              <dt>{ar ? "العقد" : "Contract"}</dt>
              <dd>{ar ? "غير متاح" : "Unavailable"}</dd>
            </div>
            <div>
              <dt>{ar ? "الإصدار" : "Release"}</dt>
              <dd>{ar ? "ما بعد الإطلاق الأولي" : "Post-MVP"}</dd>
            </div>
          </dl>
        </aside>
      </div>
    </section>
  );
}

function message(
  kind: Exclude<DeliveryBoardState["kind"], "success">,
  ar: boolean,
): string {
  const messages = {
    loading: ["جارٍ التحقق من عقد التوصيل", "Checking the delivery contract"],
    empty: ["لا توجد بيانات توصيل", "No delivery data"],
    "filtered-empty": ["لا توجد نتائج مطابقة", "No matching delivery results"],
    disabled: ["التوصيل غير مفعّل", "Delivery is disabled"],
    "permission-limited": [
      "الوصول إلى التوصيل غير متاح",
      "Delivery access is unavailable",
    ],
    "not-found": ["الصفحة غير متاحة", "Page unavailable"],
    validation: ["تعذر التحقق من الطلب", "The request could not be validated"],
    conflict: ["تغيرت البيانات على الخادم", "The server data has changed"],
    "rate-limited": ["طلبات كثيرة جدًا", "Too many requests"],
    "integration-error": [
      "خدمة التوصيل غير متاحة",
      "Delivery service is unavailable",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    submitting: ["جارٍ إرسال الطلب", "Submitting request"],
    "contract-unavailable": [
      "وحدة التوصيل مؤجلة لما بعد الإطلاق الأولي",
      "Delivery is deferred until after MVP",
    ],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function isErrorState(kind: DeliveryBoardState["kind"]): boolean {
  return [
    "not-found",
    "validation",
    "conflict",
    "rate-limited",
    "integration-error",
    "offline",
  ].includes(kind);
}

export default DeliveryBoardPage;
