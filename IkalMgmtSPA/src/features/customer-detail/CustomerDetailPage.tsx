import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { customerDetailQueryKey, type CustomerDetailState } from "./model";

export function CustomerDetailPage({
  customerId,
  locale,
  scope,
  state = "disabled",
}: {
  readonly customerId: string;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: CustomerDetailState;
}) {
  const ar = locale === "ar";
  return (
    <section
      aria-labelledby="customer-detail-title"
      className="customer-detail-page"
      data-query-scope={customerDetailQueryKey(scope, customerId)
        .slice(3)
        .join(":")}
    >
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "العملاء", "تفاصيل العميل"]
            : ["Home", "Customers", "Customer detail"]
        }
        title={ar ? "تفاصيل العميل" : "Customer Detail"}
      />
      <h1 id="customer-detail-title">
        {ar ? "تفاصيل العميل" : "Customer Detail"}
      </h1>
      <section
        aria-busy={state === "loading" || state === "submitting"}
        role={
          state === "validation" ||
          state === "not-found" ||
          state === "integration-error"
            ? "alert"
            : "status"
        }
      >
        <h2>{stateMessage(state, ar)}</h2>
        <p>
          {ar
            ? "عقد ملف العميل الكامل والسجل وإجراءات الحالة غير مكتمل."
            : "The complete customer profile, history, and status-action contract is incomplete."}
        </p>
      </section>
    </section>
  );
}

function stateMessage(state: CustomerDetailState, ar: boolean): string {
  const messages = {
    loading: ["جارٍ التحقق من تفاصيل العميل", "Checking customer detail"],
    empty: ["لا توجد تفاصيل متاحة", "No customer detail is available"],
    "filtered-empty": ["لا توجد سجلات مطابقة", "No customer records match"],
    "permission-limited": [
      "الوصول إلى التفاصيل محدود",
      "Customer detail access is limited",
    ],
    validation: ["عقد التحقق غير مكتمل", "Validation contract is incomplete"],
    conflict: [
      "تم تحديث ملف العميل على الخادم",
      "Customer data changed on the server",
    ],
    "rate-limited": [
      "طلبات كثيرة، حاول لاحقًا",
      "Too many requests; try again later",
    ],
    "not-found": ["تعذر العثور على العميل", "Customer was not found"],
    "integration-error": [
      "تعذر تحميل تفاصيل العميل",
      "Customer detail could not be loaded",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: ["تفاصيل العميل غير متاحة", "Customer Detail is unavailable"],
    submitting: ["لا يمكن إرسال الإجراء", "Customer action is unavailable"],
  } as const;
  return messages[state][ar ? 0 : 1];
}

export default CustomerDetailPage;
