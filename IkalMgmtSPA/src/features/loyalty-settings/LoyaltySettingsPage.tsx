import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { loyaltySettingsQueryKey, type LoyaltySettingsState } from "./model";

export function LoyaltySettingsPage({
  locale,
  scope,
  state = "disabled",
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: LoyaltySettingsState;
}) {
  const ar = locale === "ar";
  return (
    <section
      aria-labelledby="loyalty-settings-title"
      className="loyalty-settings-page"
      data-query-scope={loyaltySettingsQueryKey(scope).slice(2).join(":")}
    >
      <PageMeta
        breadcrumbs={
          ar ? ["الرئيسية", "إعدادات الولاء"] : ["Home", "Loyalty settings"]
        }
        title={ar ? "إعدادات الولاء" : "Loyalty Settings"}
      />
      <h1 id="loyalty-settings-title">
        {ar ? "إعدادات الولاء" : "Loyalty Settings"}
      </h1>
      <section
        aria-busy={state === "loading" || state === "submitting"}
        className="loyalty-contract-state"
        role={
          state === "validation" || state === "integration-error"
            ? "alert"
            : "status"
        }
      >
        <h2>{stateMessage(state, ar)}</h2>
        <p>
          {ar
            ? "وحدة الولاء اختيارية ومؤجلة لما بعد النسخة الأولية. لا توجد عقود أو صلاحيات إدارة معتمدة."
            : "Loyalty is optional and deferred until post-MVP. No management contracts or permissions are approved."}
        </p>
      </section>
    </section>
  );
}

function stateMessage(state: LoyaltySettingsState, ar: boolean): string {
  const messages = {
    loading: ["جارٍ التحقق من عقد الولاء", "Checking the loyalty contract"],
    empty: ["لا يوجد عقد بيانات للولاء", "No loyalty data contract exists"],
    "filtered-empty": [
      "لا يوجد عقد فلاتر للولاء",
      "No loyalty filter contract exists",
    ],
    "permission-limited": [
      "صلاحيات الولاء غير معرّفة",
      "Loyalty permissions are undefined",
    ],
    validation: ["قواعد التحقق غير معرّفة", "Validation rules are undefined"],
    conflict: ["عقد التعارض غير معرّف", "Conflict contract is undefined"],
    "rate-limited": [
      "عقد تحديد المعدل غير معرّف",
      "Rate-limit contract is undefined",
    ],
    "integration-error": [
      "وحدة الولاء غير مفعلة",
      "Loyalty module is not active",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: ["إعدادات الولاء غير متاحة", "Loyalty Settings are unavailable"],
    submitting: [
      "لا يمكن إرسال إعدادات الولاء",
      "Loyalty settings submission is unavailable",
    ],
  } as const;
  return messages[state][ar ? 0 : 1];
}

export default LoyaltySettingsPage;
