import { useState, type SyntheticEvent } from "react";
import { PageMeta } from "@shared/ui/PageMeta";
import type {
  CustomerChoice,
  LoyaltyAccount,
  LoyaltyRule,
  LoyaltyTier,
  WalletAccount,
} from "./model";

export interface LoyaltySettingsData {
  readonly rules: readonly LoyaltyRule[];
  readonly tiers: readonly LoyaltyTier[];
  readonly customers: readonly CustomerChoice[];
  readonly loyalty: LoyaltyAccount | null;
  readonly wallet: WalletAccount | null;
}
export type LoyaltyPageState =
  | "loading"
  | "permission-limited"
  | "not-found"
  | "validation"
  | "conflict"
  | "rate-limited"
  | "integration-error"
  | "offline"
  | "success"
  | "submitting";
interface Props {
  readonly locale: "ar" | "en";
  readonly state: LoyaltyPageState;
  readonly data?: LoyaltySettingsData;
  readonly selectedCustomerId: string | null;
  readonly canManage: boolean;
  readonly canAdjustPoints: boolean;
  readonly canAdjustWallet: boolean;
  readonly onSearch: (v: string) => void;
  readonly onSelectCustomer: (v: string | null) => void;
  readonly onCreateRule: (v: FormData) => Promise<void>;
  readonly onCreateTier: (v: FormData) => Promise<void>;
  readonly onTransitionRule: (v: LoyaltyRule) => Promise<void>;
  readonly onAdjustPoints: (v: FormData) => Promise<void>;
  readonly onAdjustWallet: (v: FormData) => Promise<void>;
  readonly onRunExpiry: () => Promise<void>;
  readonly onRetry?: () => void;
}
export function LoyaltySettingsPage(p: Props) {
  const ar = p.locale === "ar",
    busy = p.state === "loading" || p.state === "submitting";
  if (
    p.state !== "success" &&
    p.state !== "loading" &&
    p.state !== "submitting"
  )
    return (
      <main className="loyalty-settings-page">
        <section className="loyalty-state-card" role="status">
          <span aria-hidden="true" className="loyalty-state-card__icon">
            !
          </span>
          <h1>{ar ? "الولاء والمحفظة" : "Loyalty and wallet"}</h1>
          <p role="alert">{loyaltyFailureMessage(p.state, ar)}</p>
          {["integration-error", "offline", "rate-limited"].includes(p.state) &&
          p.onRetry !== undefined ? (
            <button
              className="loyalty-button loyalty-button--filled"
              onClick={p.onRetry}
              type="button"
            >
              {ar ? "إعادة المحاولة" : "Try again"}
            </button>
          ) : null}
        </section>
      </main>
    );
  return (
    <main aria-busy={busy} className="loyalty-settings-page">
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "التسويق", "الولاء"]
            : ["Home", "Marketing", "Loyalty"]
        }
        title={ar ? "الولاء والمحفظة" : "Loyalty and wallet"}
      />
      <header className="loyalty-page-header">
        <div>
          <p className="loyalty-page-eyebrow">
            {ar ? "الاحتفاظ بالعملاء" : "Customer retention"}
          </p>
          <h1>{ar ? "الولاء والمحفظة" : "Loyalty and wallet"}</h1>
          <p className="loyalty-page-supporting-text">
            {ar
              ? "إدارة قواعد الكسب ومستويات العملاء والأرصدة والسجلات من مساحة عمل واحدة."
              : "Manage earning rules, customer tiers, balances, and ledgers from one workspace."}
          </p>
        </div>
        <div
          className="loyalty-page-metrics"
          aria-label={ar ? "ملخص الولاء" : "Loyalty summary"}
        >
          <span>
            <strong>{p.data?.rules.length ?? 0}</strong>
            {ar ? "قواعد" : "Rules"}
          </span>
          <span>
            <strong>{p.data?.tiers.length ?? 0}</strong>
            {ar ? "مستويات" : "Tiers"}
          </span>
          <span>
            <strong>{p.data?.customers.length ?? 0}</strong>
            {ar ? "عملاء" : "Customers"}
          </span>
        </div>
      </header>
      {busy && (
        <p className="loyalty-progress" role="status">
          <span aria-hidden="true" />
          {ar ? "جارٍ المعالجة…" : "Working…"}
        </p>
      )}
      <div className="loyalty-settings-layout">
        <section className="loyalty-m3-card loyalty-rules-card">
          <SectionHeading
            ar={ar}
            index="01"
            title={ar ? "قواعد الولاء" : "Loyalty rules"}
            supporting={
              ar
                ? "تحكم في طريقة اكتساب النقاط واستبدالها وانتهائها."
                : "Control how points are earned, redeemed, and expired."
            }
          />
          {p.canManage && (
            <details className="loyalty-create-panel">
              <summary>
                {ar ? "إنشاء قاعدة جديدة" : "Create a new rule"}
              </summary>
              <RuleForm ar={ar} busy={busy} submit={p.onCreateRule} />
            </details>
          )}
          <div className="loyalty-table-container">
            <table className="loyalty-data-table">
              <caption>{ar ? "إصدارات القواعد" : "Versioned rules"}</caption>
              <thead>
                <tr>
                  <th>{ar ? "الرمز" : "Code"}</th>
                  <th>{ar ? "النوع" : "Type"}</th>
                  <th>{ar ? "الإصدار" : "Version"}</th>
                  <th>{ar ? "الصلاحية" : "Validity"}</th>
                  <th>{ar ? "الحالة" : "Status"}</th>
                  <th>{ar ? "الإجراء" : "Action"}</th>
                </tr>
              </thead>
              <tbody>
                {p.data?.rules.length === 0 ? (
                  <tr>
                    <td className="loyalty-table-empty" colSpan={6}>
                      {ar
                        ? "لا توجد قواعد ولاء في هذا النطاق."
                        : "No loyalty rules exist in this scope."}
                    </td>
                  </tr>
                ) : null}
                {p.data?.rules.map((r) => (
                  <tr key={r.id}>
                    <td>
                      <bdi className="loyalty-code">{r.code}</bdi>
                    </td>
                    <td>{r.ruleType}</td>
                    <td>{r.ruleVersion}</td>
                    <td className="loyalty-validity">
                      <time>{r.validFrom}</time>
                      {r.validTo ? <time>{r.validTo}</time> : null}
                    </td>
                    <td>
                      <StatusBadge status={r.status} />
                    </td>
                    <td>
                      {p.canManage && (
                        <button
                          className="loyalty-button loyalty-button--tonal"
                          disabled={busy}
                          onClick={() => void p.onTransitionRule(r)}
                          type="button"
                        >
                          {r.status === "ACTIVE"
                            ? ar
                              ? "إلغاء التنشيط"
                              : "Deactivate"
                            : ar
                              ? "تنشيط"
                              : "Activate"}
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>

        <section className="loyalty-m3-card loyalty-tiers-card">
          <SectionHeading
            ar={ar}
            index="02"
            title={ar ? "مستويات الولاء" : "Loyalty tiers"}
            supporting={
              ar
                ? "عرّف مراحل التقدم والمزايا التي يحصل عليها العملاء."
                : "Define progression thresholds and customer benefits."
            }
          />
          {p.canManage && (
            <details className="loyalty-create-panel">
              <summary>{ar ? "إنشاء مستوى جديد" : "Create a new tier"}</summary>
              <TierForm ar={ar} busy={busy} submit={p.onCreateTier} />
            </details>
          )}
          {p.data?.tiers.length === 0 ? (
            <div className="loyalty-empty-state">
              <p>
                {ar
                  ? "لا توجد مستويات بعد."
                  : "No tiers have been created yet."}
              </p>
            </div>
          ) : (
            <ul className="loyalty-tier-grid">
              {p.data?.tiers.map((t) => (
                <li key={t.id}>
                  <div className="loyalty-tier-card__header">
                    <bdi className="loyalty-code">{t.code}</bdi>
                    <StatusBadge status={t.status} />
                  </div>
                  <h3>{ar ? t.nameAr : t.nameEn}</h3>
                  <p>
                    <strong>{t.thresholdPoints}</strong>
                    {ar ? " نقطة مطلوبة" : " points required"}
                  </p>
                </li>
              ))}
            </ul>
          )}
        </section>

        <section className="loyalty-m3-card loyalty-accounts-card">
          <SectionHeading
            ar={ar}
            index="03"
            title={ar ? "الحسابات والسجلات" : "Accounts and ledgers"}
            supporting={
              ar
                ? "اختر عميلاً لمراجعة الرصيد والتسويات والسجل الكامل."
                : "Select a customer to review balances, adjustments, and complete history."
            }
          />
          <div className="loyalty-customer-toolbar">
            <label className="loyalty-field loyalty-search-field">
              <span>{ar ? "بحث العميل" : "Customer search"}</span>
              <input
                aria-label={ar ? "بحث العميل" : "Customer search"}
                placeholder={
                  ar ? "الاسم أو رقم الهاتف" : "Name or phone number"
                }
                type="search"
                onChange={(e) => {
                  p.onSearch(e.currentTarget.value);
                }}
              />
            </label>
            <label className="loyalty-field">
              <span>{ar ? "العميل" : "Customer"}</span>
              <select
                aria-label={ar ? "العميل" : "Customer"}
                value={p.selectedCustomerId ?? ""}
                onChange={(e) => {
                  p.onSelectCustomer(e.currentTarget.value || null);
                }}
              >
                <option value="">
                  {ar ? "اختر عميلاً" : "Select a customer"}
                </option>
                {p.data?.customers.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.displayName} · {c.maskedPhone}
                  </option>
                ))}
              </select>
            </label>
          </div>

          {p.selectedCustomerId === null ? (
            <div className="loyalty-empty-state loyalty-empty-state--account">
              <span aria-hidden="true">◎</span>
              <h3>{ar ? "اختر حساب عميل" : "Choose a customer account"}</h3>
              <p>
                {ar
                  ? "ستظهر الأرصدة وخيارات التعديل والسجلات هنا."
                  : "Balances, adjustment tools, and ledgers will appear here."}
              </p>
            </div>
          ) : (
            <div className="loyalty-account-workspace">
              <div className="loyalty-balance-grid">
                {p.data?.loyalty ? (
                  <article className="loyalty-balance-card">
                    <p>{ar ? "رصيد النقاط" : "Points balance"}</p>
                    <strong>{p.data.loyalty.pointsBalance}</strong>
                    <Reconciled value={p.data.loyalty.reconciled} ar={ar} />
                  </article>
                ) : null}
                {p.data?.wallet ? (
                  <article className="loyalty-balance-card loyalty-balance-card--wallet">
                    <p>{ar ? "رصيد المحفظة" : "Wallet balance"}</p>
                    <strong>
                      {p.data.wallet.balance}{" "}
                      <small>{p.data.wallet.currency}</small>
                    </strong>
                    <Reconciled value={p.data.wallet.reconciled} ar={ar} />
                  </article>
                ) : null}
              </div>
              <div className="loyalty-adjustment-grid">
                {p.canAdjustPoints && p.data?.loyalty ? (
                  <LoyaltyWalletAdjustmentForm
                    kind="points"
                    ar={ar}
                    busy={busy}
                    submit={p.onAdjustPoints}
                  />
                ) : null}
                {p.canAdjustWallet && p.data?.wallet ? (
                  <LoyaltyWalletAdjustmentForm
                    kind="wallet"
                    ar={ar}
                    busy={busy}
                    submit={p.onAdjustWallet}
                  />
                ) : null}
              </div>
              <div className="loyalty-ledger-grid">
                {p.data?.loyalty ? (
                  <Ledger
                    title={ar ? "سجل النقاط" : "Points ledger"}
                    rows={p.data.loyalty.ledger.map((e) => [
                      e.occurredAt,
                      e.transactionType,
                      String(e.points),
                      e.sourceType,
                      e.sourceId,
                      e.auditReference,
                    ])}
                  />
                ) : null}
                {p.data?.wallet ? (
                  <Ledger
                    title={ar ? "سجل المحفظة" : "Wallet ledger"}
                    rows={p.data.wallet.ledger.map((e) => [
                      e.occurredAt,
                      e.transactionType,
                      e.amount,
                      e.sourceType,
                      e.sourceId,
                      e.auditReference,
                    ])}
                  />
                ) : null}
              </div>
            </div>
          )}
        </section>

        {p.canManage && (
          <section className="loyalty-maintenance-card">
            <div>
              <p className="loyalty-page-eyebrow">
                {ar ? "صيانة دورية" : "Scheduled maintenance"}
              </p>
              <h2>{ar ? "انتهاء النقاط المستحقة" : "Due-points expiry"}</h2>
              <p>
                {ar
                  ? "شغّل معالجة انتهاء النقاط المستحقة مع إنشاء سجلات تدقيق لكل تغيير."
                  : "Process due point lots and create an auditable entry for every change."}
              </p>
            </div>
            <button
              className="loyalty-button loyalty-button--filled"
              disabled={busy}
              onClick={() => void p.onRunExpiry()}
              type="button"
            >
              {ar ? "تشغيل انتهاء النقاط" : "Run due-points expiry"}
            </button>
          </section>
        )}
      </div>
    </main>
  );
}

function SectionHeading({
  ar,
  index,
  title,
  supporting,
}: {
  ar: boolean;
  index: string;
  title: string;
  supporting: string;
}) {
  return (
    <header className="loyalty-section-heading">
      <span aria-hidden="true">{index}</span>
      <div>
        <h2>{title}</h2>
        <p>{supporting}</p>
      </div>
      <span className="visually-hidden">{ar ? "القسم" : "Section"}</span>
    </header>
  );
}

function StatusBadge({ status }: { status: string }) {
  return (
    <span
      className={`loyalty-status-badge loyalty-status-badge--${status.toLowerCase()}`}
    >
      {status}
    </span>
  );
}

function loyaltyFailureMessage(state: LoyaltyPageState, ar: boolean): string {
  const messages = {
    "permission-limited": [
      "لا توجد صلاحية لعرض هذه الوحدة.",
      "You do not have access to this module.",
    ],
    "not-found": ["بيانات الولاء غير موجودة.", "Loyalty data was not found."],
    validation: ["نطاق الولاء غير صالح.", "The loyalty scope is invalid."],
    conflict: ["تعارضت بيانات الولاء.", "Loyalty data is in conflict."],
    "rate-limited": ["طلبات كثيرة جدًا.", "Too many requests."],
    offline: ["أنت غير متصل بالإنترنت.", "You are offline."],
    "integration-error": [
      "تعذر تحميل بيانات الولاء.",
      "Loyalty data could not be loaded.",
    ],
  } as const;
  const fallback = messages["integration-error"];
  const message =
    state in messages ? messages[state as keyof typeof messages] : fallback;
  return message[ar ? 0 : 1];
}
function fire(fn: (d: FormData) => Promise<void>) {
  return (e: SyntheticEvent<HTMLFormElement>) => {
    e.preventDefault();
    void fn(new FormData(e.currentTarget));
  };
}
function RuleForm({
  ar,
  busy,
  submit,
}: {
  ar: boolean;
  busy: boolean;
  submit: (d: FormData) => Promise<void>;
}) {
  const [ruleType, setRuleType] = useState<"EARN" | "REDEEM" | "EXPIRY">(
    "EARN",
  );
  const [feedback, setFeedback] = useState<{
    kind: "success" | "error";
    message: string;
  }>();
  const handleSubmit = (event: SyntheticEvent<HTMLFormElement>) => {
    event.preventDefault();
    const form = event.currentTarget;
    setFeedback(undefined);
    void submit(new FormData(form)).then(
      () => {
        form.reset();
        setRuleType("EARN");
        setFeedback({
          kind: "success",
          message: ar
            ? "تم إنشاء القاعدة بنجاح."
            : "Rule created successfully.",
        });
      },
      () => {
        setFeedback({
          kind: "error",
          message: ar
            ? "تعذر إنشاء القاعدة. تحقق من البيانات وحاول مرة أخرى."
            : "The rule could not be created. Check the values and try again.",
        });
      },
    );
  };
  return (
    <form className="loyalty-form" onSubmit={handleSubmit}>
      <fieldset className="loyalty-form-grid" disabled={busy}>
        <legend>{ar ? "قاعدة جديدة" : "New rule"}</legend>
        <input
          aria-label={ar ? "رمز القاعدة" : "Rule code"}
          name="code"
          placeholder={ar ? "رمز القاعدة" : "Rule code"}
          required
          pattern="[A-Za-z0-9_-]{3,80}"
        />
        <input
          aria-label={ar ? "الاسم بالإنجليزية" : "English name"}
          name="nameEn"
          placeholder={ar ? "الاسم بالإنجليزية" : "English name"}
          required
        />
        <input
          aria-label={ar ? "الاسم بالعربية" : "Arabic name"}
          name="nameAr"
          placeholder={ar ? "الاسم بالعربية" : "Arabic name"}
          required
          dir="rtl"
        />
        <select
          aria-label={ar ? "نوع القاعدة" : "Rule type"}
          name="ruleType"
          value={ruleType}
          onChange={(event) => {
            setRuleType(event.currentTarget.value as typeof ruleType);
          }}
          required
        >
          <option value="EARN">EARN</option>
          <option value="REDEEM">REDEEM</option>
          <option value="EXPIRY">EXPIRY</option>
        </select>
        {ruleType === "EARN" ? (
          <input
            aria-label={ar ? "النقاط لكل ريال" : "Points per SAR"}
            name="pointsPerSar"
            placeholder={ar ? "النقاط لكل ريال" : "Points per SAR"}
            inputMode="decimal"
            required
          />
        ) : null}
        {ruleType === "REDEEM" ? (
          <>
            <input
              aria-label={ar ? "الريال لكل نقطة" : "SAR per point"}
              name="sarPerPoint"
              placeholder={ar ? "الريال لكل نقطة" : "SAR per point"}
              inputMode="decimal"
              required
            />
            <input
              aria-label={ar ? "الحد الأدنى للنقاط" : "Minimum points"}
              name="minimumPoints"
              placeholder={ar ? "الحد الأدنى للنقاط" : "Minimum points"}
              type="number"
              min="0"
              defaultValue="0"
              required
            />
          </>
        ) : null}
        {ruleType === "EXPIRY" ? (
          <input
            aria-label={ar ? "أيام الانتهاء" : "Expiry days"}
            name="expiryDays"
            placeholder={ar ? "أيام الانتهاء" : "Expiry days"}
            type="number"
            min="1"
            required
          />
        ) : null}
        <input
          aria-label={ar ? "صالح من" : "Valid from"}
          name="validFrom"
          placeholder={ar ? "صالح من" : "Valid from"}
          type="datetime-local"
          required
        />
        <input
          aria-label={ar ? "صالح حتى" : "Valid to"}
          name="validTo"
          placeholder={ar ? "صالح حتى" : "Valid to"}
          type="datetime-local"
        />
        <button
          className="loyalty-button loyalty-button--filled loyalty-form-submit"
          type="submit"
        >
          {ar ? "إنشاء القاعدة" : "Create rule"}
        </button>
        {feedback ? (
          <p
            className={`loyalty-form-feedback loyalty-form-feedback--${feedback.kind}`}
            role={feedback.kind === "error" ? "alert" : "status"}
          >
            {feedback.message}
          </p>
        ) : null}
      </fieldset>
    </form>
  );
}
function TierForm({
  ar,
  busy,
  submit,
}: {
  ar: boolean;
  busy: boolean;
  submit: (d: FormData) => Promise<void>;
}) {
  return (
    <form className="loyalty-form" onSubmit={fire(submit)}>
      <fieldset
        className="loyalty-form-grid loyalty-tier-form-grid"
        disabled={busy}
      >
        <legend>{ar ? "مستوى جديد" : "New tier"}</legend>
        <input
          aria-label={ar ? "رمز المستوى" : "Tier code"}
          name="code"
          placeholder={ar ? "رمز المستوى" : "Tier code"}
          required
        />
        <input
          aria-label={ar ? "الاسم بالإنجليزية" : "English name"}
          name="nameEn"
          placeholder={ar ? "الاسم بالإنجليزية" : "English name"}
          required
        />
        <input
          aria-label={ar ? "الاسم بالعربية" : "Arabic name"}
          name="nameAr"
          placeholder={ar ? "الاسم بالعربية" : "Arabic name"}
          required
          dir="rtl"
        />
        <input
          aria-label={ar ? "حد النقاط" : "Points threshold"}
          name="thresholdPoints"
          placeholder={ar ? "حد النقاط" : "Points threshold"}
          type="number"
          min="0"
          required
        />
        <textarea
          aria-label={ar ? "المزايا بصيغة JSON" : "Benefits (JSON)"}
          className="loyalty-field--wide"
          name="benefits"
          placeholder={
            ar
              ? "المزايا بصيغة JSON، مثال: {}"
              : "Benefits (JSON), for example: {}"
          }
          required
        />
        <button
          className="loyalty-button loyalty-button--filled loyalty-form-submit"
          type="submit"
        >
          {ar ? "إنشاء المستوى" : "Create tier"}
        </button>
      </fieldset>
    </form>
  );
}
export function LoyaltyWalletAdjustmentForm({
  kind,
  ar,
  busy,
  submit,
}: {
  kind: "points" | "wallet";
  ar: boolean;
  busy: boolean;
  submit: (d: FormData) => Promise<void>;
}) {
  return (
    <form className="loyalty-adjustment-form" onSubmit={fire(submit)}>
      <fieldset className="loyalty-adjustment-fieldset" disabled={busy}>
        <legend>
          {kind === "points"
            ? ar
              ? "تعديل النقاط"
              : "Points adjustment"
            : ar
              ? "تعديل المحفظة"
              : "Wallet adjustment"}
        </legend>
        <input
          aria-label={ar ? "المبلغ" : "Amount"}
          name="amount"
          placeholder={ar ? "المبلغ" : "Amount"}
          required
          inputMode="decimal"
        />
        <input
          aria-label={ar ? "نوع المصدر" : "Source type"}
          name="sourceType"
          placeholder={ar ? "نوع المصدر" : "Source type"}
          required
        />
        <input
          aria-label={ar ? "معرّف المصدر" : "Source ID"}
          name="sourceId"
          placeholder={ar ? "معرّف المصدر" : "Source ID"}
          required
        />
        <input
          aria-label={ar ? "مرجع التدقيق" : "Audit reference"}
          name="auditReference"
          placeholder={ar ? "مرجع التدقيق" : "Audit reference"}
          required
        />
        <textarea
          aria-label={ar ? "السبب" : "Reason"}
          className="loyalty-field--wide"
          name="reason"
          placeholder={ar ? "سبب التعديل" : "Adjustment reason"}
          required
          minLength={3}
        />
        <button className="loyalty-button loyalty-button--tonal" type="submit">
          {ar ? "مراجعة وتأكيد" : "Review and confirm"}
        </button>
      </fieldset>
    </form>
  );
}
function Reconciled({ value, ar }: { value: boolean; ar: boolean }) {
  return (
    <p
      className={`loyalty-reconciliation loyalty-reconciliation--${value ? "ok" : "error"}`}
      role={value ? undefined : "alert"}
    >
      <span aria-hidden="true">{value ? "✓" : "!"}</span>
      {value
        ? ar
          ? "متطابق مع السجل"
          : "Ledger reconciled"
        : ar
          ? "غير متطابق"
          : "Reconciliation mismatch"}
    </p>
  );
}
function Ledger({ title, rows }: { title: string; rows: readonly string[][] }) {
  return (
    <section className="loyalty-ledger-card">
      <div className="loyalty-table-container">
        <table className="loyalty-data-table loyalty-ledger-table">
          <caption>{title}</caption>
          <thead>
            <tr>
              <th>Time</th>
              <th>Type</th>
              <th>Amount</th>
              <th>Source</th>
              <th>Source ID</th>
              <th>Audit</th>
            </tr>
          </thead>
          <tbody>
            {rows.length === 0 ? (
              <tr>
                <td className="loyalty-table-empty" colSpan={6}>
                  No ledger entries
                </td>
              </tr>
            ) : null}
            {rows.map((r, i) => (
              <tr key={`${String(r[0])}-${String(i)}`}>
                {r.map((v, j) => (
                  <td key={j}>
                    <bdi>{v}</bdi>
                  </td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  );
}
export default LoyaltySettingsPage;
