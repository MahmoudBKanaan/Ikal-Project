import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { blacklistQueryKey, type BlacklistState } from "./model";

export function BlacklistPage({
  locale,
  scope,
  state = "disabled",
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: BlacklistState;
}) {
  const ar = locale === "ar";
  return (
    <section
      aria-labelledby="blacklist-title"
      className="blacklist-page"
      data-query-scope={blacklistQueryKey(scope).slice(2).join(":")}
    >
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "العملاء", "القائمة السوداء"]
            : ["Home", "Customers", "Blacklist"]
        }
        title={ar ? "القائمة السوداء" : "Blacklist"}
      />
      <h1 id="blacklist-title">{ar ? "القائمة السوداء" : "Blacklist"}</h1>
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
            ? "عقود واجهة القائمة السوداء وصلاحياتها وقرار نطاقها غير معتمدة."
            : "Blacklist HTTP contracts, permissions, and scope decision are not approved."}
        </p>
      </section>
    </section>
  );
}

function stateMessage(state: BlacklistState, ar: boolean): string {
  const messages = {
    loading: ["جارٍ التحقق من العقد", "Checking the Blacklist contract"],
    empty: ["لا توجد حالات", "No Blacklist cases exist"],
    "filtered-empty": ["لا توجد حالات مطابقة", "No Blacklist cases match"],
    "permission-limited": [
      "صلاحيات القائمة السوداء غير معتمدة",
      "Blacklist permissions are not approved",
    ],
    validation: ["عقد التحقق غير متاح", "Validation contract is unavailable"],
    conflict: [
      "تم تحديث الحالة على الخادم",
      "Blacklist case changed on the server",
    ],
    "rate-limited": [
      "طلبات كثيرة، حاول لاحقًا",
      "Too many requests; try again later",
    ],
    "not-found": ["المورد غير متاح", "Resource is unavailable"],
    "integration-error": [
      "واجهة القائمة السوداء غير متاحة",
      "Blacklist API is unavailable",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: ["القائمة السوداء غير متاحة", "Blacklist is unavailable"],
    submitting: ["لا يمكن إرسال الحالة", "Blacklist submission is unavailable"],
  } as const;
  return messages[state][ar ? 0 : 1];
}

export default BlacklistPage;
