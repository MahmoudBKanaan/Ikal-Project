import { Fragment, useId, useState, type SyntheticEvent } from "react";
import { PageMeta } from "@shared/ui/PageMeta";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
import { formatCurrencyAmount } from "@shared/api/adapters/money";
import type {
  CustomerChoice,
  LoyaltyAccount,
  LoyaltyRule,
  LoyaltyTier,
  WalletAccount,
} from "./model";
import { tierBenefitLabels } from "./tier-benefits";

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
  const [expandedRuleId, setExpandedRuleId] = useState<string | null>(null);
  if (
    p.state !== "success" &&
    p.state !== "loading" &&
    p.state !== "submitting"
  )
    return (
      <section className="loyalty-settings-page">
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
      </section>
    );
  return (
    <section aria-busy={busy} className="loyalty-settings-page">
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
                {p.data?.rules.map((r) => {
                  const expanded = expandedRuleId === r.id;
                  const detailsId = `loyalty-rule-details-${r.id}`;
                  return (
                    <Fragment key={r.id}>
                      <tr>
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
                          <StatusBadge ar={ar} status={r.status} />
                        </td>
                        <td>
                          <div className="loyalty-rule-actions">
                            <button
                              aria-controls={detailsId}
                              aria-expanded={expanded}
                              className="loyalty-button loyalty-button--details"
                              onClick={() => {
                                setExpandedRuleId(expanded ? null : r.id);
                              }}
                              type="button"
                            >
                              {expanded
                                ? ar
                                  ? "إخفاء التفاصيل"
                                  : "Hide details"
                                : ar
                                  ? "عرض التفاصيل"
                                  : "Show details"}
                            </button>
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
                          </div>
                        </td>
                      </tr>
                      {expanded ? (
                        <tr className="loyalty-rule-details-row">
                          <td colSpan={6}>
                            <RuleDetails ar={ar} id={detailsId} rule={r} />
                          </td>
                        </tr>
                      ) : null}
                    </Fragment>
                  );
                })}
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
              {p.data?.tiers.map((t) => {
                const benefits = tierBenefitLabels(t.benefits, ar);
                return (
                  <li key={t.id}>
                    <div className="loyalty-tier-card__header">
                      <bdi className="loyalty-code">{t.code}</bdi>
                      <StatusBadge ar={ar} status={t.status} />
                    </div>
                    <h3>{ar ? t.nameAr : t.nameEn}</h3>
                    <p>
                      <strong>{t.thresholdPoints}</strong>
                      {ar ? " نقطة مطلوبة" : " points required"}
                    </p>
                    {benefits.length > 0 ? (
                      <ul
                        aria-label={ar ? "مزايا المستوى" : "Tier benefits"}
                        className="loyalty-tier-benefit-list"
                      >
                        {benefits.map((benefit) => (
                          <li key={benefit}>{benefit}</li>
                        ))}
                      </ul>
                    ) : (
                      <p>
                        {ar ? "لا توجد مزايا إضافية" : "No additional benefits"}
                      </p>
                    )}
                  </li>
                );
              })}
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
                      {formatCurrencyAmount(
                        p.data.wallet.balance,
                        p.data.wallet.currency,
                        p.locale,
                      )}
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
                      operationalValueLabel(e.transactionType, ar),
                      String(e.points),
                      operationalValueLabel(e.sourceType, ar),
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
                      operationalValueLabel(e.transactionType, ar),
                      e.amount,
                      operationalValueLabel(e.sourceType, ar),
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
    </section>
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

function StatusBadge({ ar, status }: { ar: boolean; status: string }) {
  return (
    <span
      className={`loyalty-status-badge loyalty-status-badge--${status.toLowerCase()}`}
    >
      {operationalValueLabel(status, ar)}
    </span>
  );
}

function RuleDetails({
  ar,
  id,
  rule,
}: {
  ar: boolean;
  id: string;
  rule: LoyaltyRule;
}) {
  const titleId = `${id}-title`;
  const unavailable = ar ? "غير منطبق" : "Not applicable";
  const noEndDate = ar ? "بدون تاريخ انتهاء" : "No end date";
  return (
    <section aria-labelledby={titleId} className="loyalty-rule-details" id={id}>
      <header>
        <div>
          <span>{ar ? "تفاصيل قاعدة الولاء" : "Loyalty rule details"}</span>
          <h3 id={titleId}>{ar ? rule.nameAr : rule.nameEn}</h3>
        </div>
        <StatusBadge ar={ar} status={rule.status} />
      </header>
      <dl>
        <div>
          <dt>{ar ? "الرمز" : "Code"}</dt>
          <dd>
            <bdi className="loyalty-code">{rule.code}</bdi>
          </dd>
        </div>
        <div>
          <dt>{ar ? "النوع" : "Type"}</dt>
          <dd>{rule.ruleType}</dd>
        </div>
        <div>
          <dt>{ar ? "الاسم بالإنجليزية" : "English name"}</dt>
          <dd lang="en">{rule.nameEn}</dd>
        </div>
        <div>
          <dt>{ar ? "الاسم بالعربية" : "Arabic name"}</dt>
          <dd dir="rtl" lang="ar">
            {rule.nameAr}
          </dd>
        </div>
        <div>
          <dt>{ar ? "النقاط لكل ريال" : "Points per SAR"}</dt>
          <dd>{rule.pointsPerSar ?? unavailable}</dd>
        </div>
        <div>
          <dt>{ar ? "الريال لكل نقطة" : "SAR per point"}</dt>
          <dd>{rule.sarPerPoint ?? unavailable}</dd>
        </div>
        <div>
          <dt>{ar ? "الحد الأدنى للنقاط" : "Minimum points"}</dt>
          <dd>{rule.minimumPoints}</dd>
        </div>
        <div>
          <dt>{ar ? "أيام الانتهاء" : "Expiry days"}</dt>
          <dd>{rule.expiryDays ?? unavailable}</dd>
        </div>
        <div>
          <dt>{ar ? "نوع النطاق" : "Scope type"}</dt>
          <dd>{operationalValueLabel(rule.scopeType, ar)}</dd>
        </div>
        <div>
          <dt>{ar ? "معرّف النطاق" : "Scope ID"}</dt>
          <dd>
            <bdi>{rule.scopeId ?? unavailable}</bdi>
          </dd>
        </div>
        <div>
          <dt>{ar ? "صالح من" : "Valid from"}</dt>
          <dd>
            <time dateTime={rule.validFrom}>{rule.validFrom}</time>
          </dd>
        </div>
        <div>
          <dt>{ar ? "صالح حتى" : "Valid to"}</dt>
          <dd>
            {rule.validTo ? (
              <time dateTime={rule.validTo}>{rule.validTo}</time>
            ) : (
              noEndDate
            )}
          </dd>
        </div>
        <div>
          <dt>{ar ? "إصدار القاعدة" : "Rule version"}</dt>
          <dd>{rule.ruleVersion}</dd>
        </div>
        <div>
          <dt>{ar ? "إصدار السجل" : "Record version"}</dt>
          <dd>{rule.version}</dd>
        </div>
      </dl>
    </section>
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
      <fieldset
        aria-labelledby="loyalty-new-rule-title"
        className="loyalty-form-grid"
        disabled={busy}
      >
        <h3 className="loyalty-form-title" id="loyalty-new-rule-title">
          {ar ? "قاعدة جديدة" : "New rule"}
        </h3>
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
          <option value="EARN">{operationalValueLabel("EARN", ar)}</option>
          <option value="REDEEM">{operationalValueLabel("REDEEM", ar)}</option>
          <option value="EXPIRY">{operationalValueLabel("EXPIRY", ar)}</option>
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
        aria-labelledby="loyalty-new-tier-title"
        className="loyalty-form-grid loyalty-tier-form-grid"
        disabled={busy}
      >
        <h3 className="loyalty-form-title" id="loyalty-new-tier-title">
          {ar ? "مستوى جديد" : "New tier"}
        </h3>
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
        <section
          aria-label={ar ? "مزايا المستوى" : "Tier benefits"}
          className="loyalty-tier-benefits-card"
        >
          <select
            aria-label={ar ? "مضاعف النقاط" : "Points multiplier"}
            defaultValue=""
            name="pointsMultiplier"
          >
            <option value="" disabled>
              {ar ? "مضاعف النقاط" : "Points multiplier"}
            </option>
            <option value="1">1×</option>
            <option value="1.25">1.25×</option>
            <option value="1.5">1.5×</option>
            <option value="2">2×</option>
            <option value="3">3×</option>
          </select>
          <input
            aria-label={ar ? "نسبة خصم الطلب" : "Order discount percentage"}
            inputMode="decimal"
            max="100"
            min="0"
            name="orderDiscountPercent"
            placeholder={ar ? "نسبة خصم الطلب" : "Order discount percentage"}
            step="0.1"
            type="number"
          />
          <input
            aria-label={ar ? "نقاط مكافأة الميلاد" : "Birthday bonus points"}
            max="1000000"
            min="0"
            name="birthdayBonusPoints"
            placeholder={ar ? "نقاط مكافأة الميلاد" : "Birthday bonus points"}
            step="1"
            type="number"
          />
          <BenefitSelector
            ar={ar}
            name="freeDelivery"
            titleAr="التوصيل المجاني"
            titleEn="Free delivery"
          />
          <BenefitSelector
            ar={ar}
            name="exclusiveOffers"
            titleAr="العروض الحصرية"
            titleEn="Exclusive offers"
          />
          <BenefitSelector
            ar={ar}
            name="prioritySupport"
            titleAr="الدعم بأولوية"
            titleEn="Priority support"
          />
          <textarea
            aria-label={
              ar ? "وصف الميزة بالإنجليزية" : "English benefit description"
            }
            maxLength={255}
            name="benefitDescriptionEn"
            placeholder={
              ar ? "وصف الميزة بالإنجليزية" : "English benefit description"
            }
          />
          <textarea
            aria-label={
              ar ? "وصف الميزة بالعربية" : "Arabic benefit description"
            }
            dir="rtl"
            maxLength={255}
            name="benefitDescriptionAr"
            placeholder={
              ar ? "وصف الميزة بالعربية" : "Arabic benefit description"
            }
          />
        </section>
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

function BenefitSelector({
  ar,
  name,
  titleAr,
  titleEn,
}: {
  ar: boolean;
  name: string;
  titleAr: string;
  titleEn: string;
}) {
  const title = ar ? titleAr : titleEn;
  return (
    <select aria-label={title} defaultValue="" name={name}>
      <option value="" disabled>
        {title}
      </option>
      <option value="true">{ar ? "مضمّن" : "Included"}</option>
      <option value="false">{ar ? "غير مضمّن" : "Not included"}</option>
    </select>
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
  const titleId = useId();
  const title =
    kind === "points"
      ? ar
        ? "تعديل النقاط"
        : "Points adjustment"
      : ar
        ? "تعديل المحفظة"
        : "Wallet adjustment";

  return (
    <form className="loyalty-adjustment-form" onSubmit={fire(submit)}>
      <fieldset
        aria-labelledby={titleId}
        className="loyalty-adjustment-fieldset"
        disabled={busy}
      >
        <h3 className="loyalty-adjustment-title" id={titleId}>
          {title}
        </h3>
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
