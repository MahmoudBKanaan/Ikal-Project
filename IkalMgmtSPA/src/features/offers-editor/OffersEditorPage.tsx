import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { offersEditorQueryKey, type OffersEditorState } from "./model";

export function OffersEditorPage({
  locale,
  scope,
  state = "disabled",
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: OffersEditorState;
}) {
  const ar = locale === "ar";
  return (
    <section
      aria-labelledby="offers-editor-title"
      className="offers-editor-page"
      data-query-scope={offersEditorQueryKey(scope).slice(2).join(":")}
    >
      <PageMeta
        breadcrumbs={ar ? ["الرئيسية", "العروض"] : ["Home", "Offers"]}
        title={ar ? "محرر العروض" : "Offers Editor"}
      />
      <h1 id="offers-editor-title">{ar ? "محرر العروض" : "Offers Editor"}</h1>
      <section
        aria-busy={state === "loading" || state === "submitting"}
        className="offers-contract-state"
        role={state === "validation" ? "alert" : "status"}
      >
        <h2>{offerStateMessage(state, ar)}</h2>
        <p>
          {ar
            ? "وحدة العروض وقسائم الخصم مؤجلة لما بعد النسخة الأولية ولا توجد عقود أو صلاحيات إدارة معتمدة."
            : "Offers and coupons are quarantined post-MVP; no management contracts or permissions are approved."}
        </p>
      </section>
    </section>
  );
}

function offerStateMessage(state: OffersEditorState, ar: boolean): string {
  const messages = {
    loading: ["جارٍ التحقق من عقد العروض", "Checking the offers contract"],
    empty: ["لا يوجد عقد بيانات للعروض", "No offers data contract exists"],
    "filtered-empty": [
      "لا يوجد عقد فلاتر للعروض",
      "No offers filter contract exists",
    ],
    "permission-limited": [
      "صلاحيات العروض غير معرّفة",
      "Offer permissions are undefined",
    ],
    validation: ["قواعد التحقق غير معرّفة", "Validation rules are undefined"],
    conflict: ["عقد التعارض غير معرّف", "Conflict contract is undefined"],
    "rate-limited": [
      "عقد تحديد المعدل غير معرّف",
      "Rate-limit contract is undefined",
    ],
    "integration-error": [
      "وحدة العروض غير مفعلة",
      "Offers module is not active",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: ["محرر العروض غير متاح", "Offers Editor is unavailable"],
    submitting: ["لا يمكن إرسال عرض", "Offer submission is unavailable"],
  } as const;
  return messages[state][ar ? 0 : 1];
}

export default OffersEditorPage;
