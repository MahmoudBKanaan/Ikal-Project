import { useState } from "react";
import {
  formatRiyadhInstant,
  parseUtcInstant,
} from "@shared/api/adapters/date-time";
import { formatCurrencyAmount } from "@shared/api/adapters/money";
import type { RatingModerationAction } from "./api";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
import { SpaLink } from "@shared/ui/SpaLink";
import { LoyaltyWalletAdjustmentForm } from "@features/loyalty-settings/LoyaltySettingsPage";
import {
  customerDetailQueryKey,
  customerDetailSections,
  isOpenPrivacyRequest,
  relatedCustomerResourceHref,
  type CustomerDetailSection,
  type CustomerDetailState,
  type PrivacyRequestOutcome,
  type ServiceabilityAssessment,
} from "./model";
import type { OutletOptionViewModel } from "@features/branch-selector/model";

export function CustomerDetailPage({
  customerId,
  locale,
  scope,
  state = { kind: "disabled" },
  canLoadSensitive = false,
  canAdjustLoyalty = false,
  canAdjustWallet = false,
  canManagePrivacy = false,
  permittedSections = customerDetailSections,
  onSelectSection,
  onSelectPrivacyRequest,
  onModerateRating,
  onAdjustLoyalty,
  onAdjustWallet,
  onResolvePrivacy,
  outlets = [],
  onAssessServiceability,
  onRetryAddresses,
}: {
  readonly customerId: string;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: CustomerDetailState;
  readonly canLoadSensitive?: boolean;
  readonly canAdjustLoyalty?: boolean;
  readonly canAdjustWallet?: boolean;
  readonly canManagePrivacy?: boolean;
  readonly permittedSections?: readonly CustomerDetailSection[];
  readonly onSelectSection?: (section: CustomerDetailSection) => void;
  readonly onSelectPrivacyRequest?: (requestId: string) => void;
  readonly onModerateRating?: (
    id: string,
    action: RatingModerationAction,
    reason: string,
  ) => Promise<void>;
  readonly onAdjustLoyalty?: (data: FormData) => Promise<void>;
  readonly onAdjustWallet?: (data: FormData) => Promise<void>;
  readonly onResolvePrivacy?: (
    requestId: string,
    outcome: PrivacyRequestOutcome,
    reason: string,
    notes: string,
    version: number,
  ) => Promise<void>;
  readonly outlets?: readonly OutletOptionViewModel[];
  readonly onAssessServiceability?: (
    addressId: string,
    outletId: string,
  ) => Promise<ServiceabilityAssessment>;
  readonly onRetryAddresses?: () => void;
}) {
  const ar = locale === "ar";
  const [moderationReason, setModerationReason] = useState("");
  const [moderatingId, setModeratingId] = useState<string | null>(null);
  const [moderationError, setModerationError] = useState(false);
  const [privacyOutcome, setPrivacyOutcome] =
    useState<PrivacyRequestOutcome>("COMPLETED");
  const [privacyReason, setPrivacyReason] = useState("");
  const [privacyNotes, setPrivacyNotes] = useState("");
  const [privacyAudit, setPrivacyAudit] = useState(false);
  const [privacyError, setPrivacyError] = useState(false);
  const [serviceability, setServiceability] = useState<{
    readonly addressId: string;
    readonly outletId: string;
    readonly result: ServiceabilityAssessment | null;
    readonly busy: boolean;
    readonly error: boolean;
  } | null>(null);
  const selected = state.kind === "success" ? state.selectedSection : "profile";
  const busy =
    state.kind === "loading" ||
    state.kind === "submitting" ||
    (state.kind === "success" && state.sectionLoading);
  return (
    <section
      aria-labelledby="customer-detail-title"
      className="customer-detail-page"
      data-query-scope={customerDetailQueryKey(scope, customerId)
        .slice(3)
        .join(":")}
      data-selected-section={selected}
    >
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "العملاء", "تفاصيل العميل"]
            : ["Home", "Customers", "Customer detail"]
        }
        title={ar ? "تفاصيل العميل" : "Customer Detail"}
      />
      <header className="customer-detail-hero">
        <span aria-hidden="true" className="customer-detail-hero__icon">
          <svg viewBox="0 0 24 24">
            <path d="M12 12.25a4.25 4.25 0 1 0 0-8.5 4.25 4.25 0 0 0 0 8.5Zm0 2c-4.15 0-7.5 2.3-7.5 5.15 0 .47.38.85.85.85h13.3a.85.85 0 0 0 .85-.85c0-2.85-3.35-5.15-7.5-5.15Z" />
          </svg>
        </span>
        <div className="customer-detail-hero__copy">
          <span className="customer-detail-hero__eyebrow">
            {ar ? "إدارة علاقات العملاء" : "Customer management"}
          </span>
          <h1 id="customer-detail-title">
            {ar ? "تفاصيل العميل" : "Customer Detail"}
          </h1>
          <p>
            {ar
              ? "ملف موحد لبيانات العميل ونشاطه وخدماته."
              : "A unified view of the customer profile, activity, and services."}
          </p>
        </div>
        {state.kind === "success" ? (
          <span className="customer-detail-hero__status">
            <span aria-hidden="true" />
            <bdi>{operationalValueLabel(state.customer.status, ar)}</bdi>
          </span>
        ) : null}
      </header>
      <section
        aria-busy={busy}
        className="customer-detail-workspace"
        data-state={state.kind}
        role={
          state.kind === "validation" ||
          state.kind === "not-found" ||
          state.kind === "integration-error" ||
          state.kind === "permission-limited"
            ? "alert"
            : "status"
        }
      >
        <h2 className="customer-detail-state-title">
          {stateMessage(state.kind, ar)}
        </h2>
        {state.kind === "success" ? (
          <>
            <div className="customer-detail-sections" role="tablist">
              {permittedSections.map((section) => (
                <button
                  aria-selected={selected === section}
                  disabled={onSelectSection === undefined}
                  key={section}
                  onClick={() => onSelectSection?.(section)}
                  role="tab"
                  type="button"
                >
                  {sectionLabel(section, ar)}
                </button>
              ))}
            </div>
            <div className="customer-detail-content">
              <CustomerSectionHeader
                ar={ar}
                count={sectionCount(state, selected)}
                section={selected}
              />
              {selected === "profile" ? (
                <dl className="customer-detail-fields">
                  <div>
                    <dt>{ar ? "الاسم" : "Name"}</dt>
                    <dd>{state.customer.fullName}</dd>
                  </div>
                  <div>
                    <dt>{ar ? "الحالة" : "Status"}</dt>
                    <dd>
                      <bdi>
                        {operationalValueLabel(state.customer.status, ar)}
                      </bdi>
                    </dd>
                  </div>
                  <div>
                    <dt>{ar ? "تاريخ التسجيل" : "Registered"}</dt>
                    <dd>
                      <time dateTime={state.customer.createdAt}>
                        {formatRiyadhInstant(state.customer.createdAt, locale)}
                      </time>
                    </dd>
                  </div>
                  {canLoadSensitive ? (
                    <>
                      <div>
                        <dt>{ar ? "الهاتف" : "Phone"}</dt>
                        <dd>
                          <bdi>{state.customer.phone}</bdi>
                        </dd>
                      </div>
                      <div>
                        <dt>{ar ? "البريد" : "Email"}</dt>
                        <dd>
                          <bdi>
                            {state.customer.email ??
                              (ar ? "غير متوفر" : "Not provided")}
                          </bdi>
                        </dd>
                      </div>
                    </>
                  ) : (
                    <p>
                      {ar
                        ? "حقول التواصل الحساسة تتطلب صلاحية قراءة حساسة."
                        : "Sensitive contact fields require sensitive-read permission."}
                    </p>
                  )}
                </dl>
              ) : null}
              {selected === "addresses" ? (
                state.addressesState === "loading" ||
                state.addressesState === "idle" ? (
                  <p>{ar ? "جارٍ تحميل العناوين" : "Loading addresses"}</p>
                ) : state.addressesState !== "success" ? (
                  <div className="customer-address-load-error" role="alert">
                    <p>{addressLoadErrorMessage(state.addressesState, ar)}</p>
                    {onRetryAddresses ? (
                      <button onClick={onRetryAddresses} type="button">
                        {ar ? "إعادة المحاولة" : "Retry"}
                      </button>
                    ) : null}
                  </div>
                ) : state.addresses !== null && state.addresses.length === 0 ? (
                  <p>{ar ? "لا توجد عناوين" : "No addresses"}</p>
                ) : state.addresses !== null ? (
                  <ul className="customer-address-list">
                    {state.addresses.map((address) => (
                      <li key={address.id}>
                        <header className="customer-card-header">
                          <span
                            aria-hidden="true"
                            className="customer-card-icon"
                          >
                            {address.defaultAddress ? "⌂" : "◎"}
                          </span>
                          <div>
                            <strong>{address.label}</strong>
                            <span>
                              {ar ? "عنوان العميل" : "Customer address"}
                            </span>
                          </div>
                          {address.defaultAddress ? (
                            <span className="customer-status-chip customer-status-chip--accent">
                              {ar ? "افتراضي" : "Default"}
                            </span>
                          ) : null}
                        </header>
                        <p>
                          <bdi>{address.addressLine}</bdi>
                        </p>
                        <p>
                          <bdi>
                            {address.district}, {address.city}
                          </bdi>
                        </p>
                        <dl>
                          <dt>{ar ? "حالة الحل" : "Resolution"}</dt>
                          <dd>{address.locationResolutionStatus}</dd>
                          <dt>{ar ? "المدينة النظامية" : "Canonical city"}</dt>
                          <dd>
                            {(ar
                              ? address.canonicalCityNameAr
                              : address.canonicalCityNameEn) ?? "—"}{" "}
                            · <bdi>{address.cityId ?? "—"}</bdi>
                          </dd>
                          <dt>
                            {ar ? "الحي النظامي" : "Canonical neighborhood"}
                          </dt>
                          <dd>
                            {(ar
                              ? address.canonicalNeighborhoodNameAr
                              : address.canonicalNeighborhoodNameEn) ??
                              "—"}{" "}
                            · <bdi>{address.neighborhoodId ?? "—"}</bdi>
                          </dd>
                          <dt>{ar ? "النص القديم" : "Legacy text"}</dt>
                          <dd>
                            <bdi>
                              {address.city} · {address.district}
                            </bdi>
                          </dd>
                          <dt>{ar ? "الإحداثيات" : "Coordinates"}</dt>
                          <dd>
                            <bdi>
                              {address.latitude ?? "—"},{" "}
                              {address.longitude ?? "—"}
                            </bdi>
                          </dd>
                        </dl>
                        {onAssessServiceability && outlets.length > 0 ? (
                          <div className="customer-address-serviceability">
                            <label>
                              {ar
                                ? "فرع فحص قابلية الخدمة"
                                : "Serviceability outlet"}
                              <select
                                value={
                                  serviceability?.addressId === address.id
                                    ? serviceability.outletId
                                    : ""
                                }
                                onChange={(event) => {
                                  setServiceability({
                                    addressId: address.id,
                                    outletId: event.target.value,
                                    result: null,
                                    busy: false,
                                    error: false,
                                  });
                                }}
                              >
                                <option value="">—</option>
                                {outlets
                                  .filter((value) => value.status === "ACTIVE")
                                  .map((value) => (
                                    <option key={value.id} value={value.id}>
                                      {value.name[locale]}
                                    </option>
                                  ))}
                              </select>
                            </label>
                            <button
                              disabled={
                                serviceability?.addressId !== address.id ||
                                !serviceability.outletId ||
                                serviceability.busy
                              }
                              onClick={() => {
                                void (async () => {
                                  if (serviceability?.addressId !== address.id)
                                    return;
                                  const current = serviceability;
                                  setServiceability({
                                    ...current,
                                    busy: true,
                                    error: false,
                                  });
                                  try {
                                    const result = await onAssessServiceability(
                                      address.id,
                                      current.outletId,
                                    );
                                    setServiceability({
                                      ...current,
                                      result,
                                      busy: false,
                                      error: false,
                                    });
                                  } catch {
                                    setServiceability({
                                      ...current,
                                      busy: false,
                                      error: true,
                                    });
                                  }
                                })();
                              }}
                            >
                              {ar ? "فحص الخدمة" : "Assess serviceability"}
                            </button>
                            {serviceability?.addressId === address.id &&
                            serviceability.error ? (
                              <p role="alert">
                                {ar
                                  ? "تعذر فحص الخدمة."
                                  : "Serviceability assessment failed."}
                              </p>
                            ) : null}
                            {serviceability?.addressId === address.id &&
                            serviceability.result ? (
                              <ServiceabilityReasoning
                                locale={locale}
                                value={serviceability.result}
                              />
                            ) : null}
                          </div>
                        ) : null}
                      </li>
                    ))}
                  </ul>
                ) : null
              ) : null}
              {selected === "orders" || selected === "complaints" ? (
                state.recordsLoading ? (
                  <p>{ar ? "جارٍ التحميل" : "Loading"}</p>
                ) : state.records.length === 0 ? (
                  <p>{ar ? "لا توجد سجلات" : "No records"}</p>
                ) : (
                  <ul className="customer-record-grid">
                    {state.records.map((record, index) => {
                      const id = displayValue(record["id"], String(index));
                      const href = relatedCustomerResourceHref(selected, id);
                      const status = displayValue(record["status"]);
                      const details = customerRecordDetails(
                        record,
                        selected,
                        locale,
                      );
                      return (
                        <li key={id}>
                          <header className="customer-record-card__header">
                            <div>
                              <span className="customer-record-card__type">
                                {selected === "orders"
                                  ? ar
                                    ? "طلب"
                                    : "Order"
                                  : ar
                                    ? "شكوى"
                                    : "Complaint"}
                              </span>
                              <SpaLink href={href}>
                                <bdi>
                                  {displayValue(
                                    record["orderNumber"] ??
                                      record["subject"] ??
                                      record["id"],
                                    id,
                                  )}
                                </bdi>
                              </SpaLink>
                            </div>
                            <span className="customer-status-chip">
                              <bdi>{operationalValueLabel(status, ar)}</bdi>
                            </span>
                          </header>
                          {details.length > 0 ? (
                            <dl className="customer-record-card__details">
                              {details.map((detail) => (
                                <div key={detail.label}>
                                  <dt>{detail.label}</dt>
                                  <dd>{detail.value}</dd>
                                </div>
                              ))}
                            </dl>
                          ) : null}
                          <SpaLink
                            className="customer-record-card__action"
                            href={href}
                          >
                            {ar ? "عرض التفاصيل" : "View details"}
                            <span aria-hidden="true">{ar ? "←" : "→"}</span>
                          </SpaLink>
                        </li>
                      );
                    })}
                  </ul>
                )
              ) : null}
              {selected === "ratings" ? (
                state.recordsLoading ? (
                  <p>{ar ? "جارٍ تحميل التقييمات" : "Loading ratings"}</p>
                ) : state.records.length === 0 ? (
                  <p>{ar ? "لا توجد تقييمات" : "No ratings"}</p>
                ) : (
                  <div className="rating-moderation-list">
                    <label>
                      {ar ? "سبب الإخفاء أو الرفض" : "Hide or reject reason"}
                      <input
                        maxLength={1000}
                        onChange={(event) => {
                          setModerationReason(event.target.value);
                        }}
                        value={moderationReason}
                      />
                    </label>
                    {moderationError ? (
                      <p role="alert">
                        {ar
                          ? "تعذر تنفيذ إجراء التقييم"
                          : "Rating action failed"}
                      </p>
                    ) : null}
                    <ul>
                      {state.records.map((record, index) => {
                        const id = displayValue(record["id"], String(index));
                        const actions = Array.isArray(record["validActions"])
                          ? (record["validActions"] as RatingModerationAction[])
                          : [];
                        return (
                          <li key={id}>
                            <header className="customer-rating-card__header">
                              <div>
                                <span>
                                  {ar ? "درجة التقييم" : "Rating score"}
                                </span>
                                <strong>
                                  {displayValue(
                                    record["rating"] ?? record["score"],
                                  )}
                                  <small>/5</small>
                                </strong>
                              </div>
                              <span className="customer-status-chip">
                                <bdi>{displayValue(record["status"])}</bdi>
                              </span>
                            </header>
                            <p>
                              {displayValue(
                                record["comment"],
                                ar ? "بلا تعليق" : "No comment",
                              )}
                            </p>
                            <div className="customer-rating-card__actions">
                              {actions.map((action) => {
                                const needsReason = action !== "PUBLISH";
                                return (
                                  <button
                                    disabled={
                                      onModerateRating === undefined ||
                                      moderatingId !== null ||
                                      (needsReason &&
                                        moderationReason.trim() === "")
                                    }
                                    key={action}
                                    onClick={() => {
                                      setModeratingId(id);
                                      setModerationError(false);
                                      void onModerateRating?.(
                                        id,
                                        action,
                                        moderationReason,
                                      )
                                        .then(() => {
                                          setModerationReason("");
                                        })
                                        .catch(() => {
                                          setModerationError(true);
                                        })
                                        .finally(() => {
                                          setModeratingId(null);
                                        });
                                    }}
                                    type="button"
                                  >
                                    {ratingActionLabel(action, ar)}
                                  </button>
                                );
                              })}
                            </div>
                          </li>
                        );
                      })}
                    </ul>
                  </div>
                )
              ) : null}
              {selected === "loyalty" ? (
                state.loyalty === null ? (
                  <p>
                    {state.sectionLoading
                      ? ar
                        ? "جارٍ تحميل الولاء"
                        : "Loading loyalty"
                      : ar
                        ? "لا يوجد حساب ولاء"
                        : "No loyalty account"}
                  </p>
                ) : (
                  <section className="customer-detail-balance-card customer-detail-balance-card--loyalty">
                    <div className="customer-balance-metric">
                      <span>{ar ? "رصيد النقاط" : "Points balance"}</span>
                      <strong>{state.loyalty.pointsBalance}</strong>
                      <small>{ar ? "نقطة متاحة" : "available points"}</small>
                    </div>
                    <p
                      className={`customer-reconciliation ${state.loyalty.reconciled ? "customer-reconciliation--success" : "customer-reconciliation--warning"}`}
                    >
                      {state.loyalty.reconciled
                        ? ar
                          ? "متطابق مع السجل"
                          : "Ledger reconciled"
                        : ar
                          ? "غير متطابق"
                          : "Reconciliation mismatch"}
                    </p>
                    {canAdjustLoyalty && onAdjustLoyalty ? (
                      <LoyaltyWalletAdjustmentForm
                        ar={ar}
                        busy={busy}
                        kind="points"
                        submit={onAdjustLoyalty}
                      />
                    ) : null}
                  </section>
                )
              ) : null}
              {selected === "wallet" ? (
                state.wallet === null ? (
                  <p>
                    {state.sectionLoading
                      ? ar
                        ? "جارٍ تحميل المحفظة"
                        : "Loading wallet"
                      : ar
                        ? "لا توجد محفظة"
                        : "No wallet account"}
                  </p>
                ) : (
                  <section className="customer-detail-balance-card customer-detail-balance-card--wallet">
                    <div className="customer-balance-metric">
                      <span>{ar ? "رصيد المحفظة" : "Wallet balance"}</span>
                      <strong>
                        {formatCurrencyAmount(
                          state.wallet.balance,
                          state.wallet.currency,
                          locale,
                        )}
                      </strong>
                      <small>
                        <bdi>{state.wallet.currency}</bdi>
                      </small>
                    </div>
                    <p
                      className={`customer-reconciliation ${state.wallet.reconciled ? "customer-reconciliation--success" : "customer-reconciliation--warning"}`}
                    >
                      {state.wallet.reconciled
                        ? ar
                          ? "متطابق مع السجل"
                          : "Ledger reconciled"
                        : ar
                          ? "غير متطابق"
                          : "Reconciliation mismatch"}
                    </p>
                    {canAdjustWallet && onAdjustWallet ? (
                      <LoyaltyWalletAdjustmentForm
                        ar={ar}
                        busy={busy}
                        kind="wallet"
                        submit={onAdjustWallet}
                      />
                    ) : null}
                  </section>
                )
              ) : null}
              {selected === "privacy" ? (
                state.sectionLoading && state.privacyRequests.length === 0 ? (
                  <p>
                    {ar
                      ? "جارٍ تحميل طلبات الخصوصية"
                      : "Loading privacy requests"}
                  </p>
                ) : state.privacyRequests.length === 0 ? (
                  <p>{ar ? "لا توجد طلبات خصوصية" : "No privacy requests"}</p>
                ) : (
                  <div className="customer-detail-privacy">
                    <ul className="customer-detail-privacy__list">
                      {state.privacyRequests.map((request) => (
                        <li key={request.id}>
                          <button
                            aria-pressed={
                              state.selectedPrivacyRequest?.id === request.id
                            }
                            onClick={() => onSelectPrivacyRequest?.(request.id)}
                            type="button"
                          >
                            <span>{request.requestType}</span>
                            <small>
                              {formatRiyadhInstant(request.submittedAt, locale)}
                            </small>
                            <span className="customer-status-chip">
                              {operationalValueLabel(request.status, ar)}
                            </span>
                          </button>
                        </li>
                      ))}
                    </ul>
                    {state.selectedPrivacyRequest ? (
                      <article className="customer-detail-privacy__detail">
                        <h3>
                          {ar ? "تفاصيل الطلب" : "Request detail"} —{" "}
                          {state.selectedPrivacyRequest.requestType}
                        </h3>
                        <dl className="customer-privacy-summary">
                          <div>
                            <dt>{ar ? "الحالة" : "Status"}</dt>
                            <dd>
                              {operationalValueLabel(
                                state.selectedPrivacyRequest.status,
                                ar,
                              )}
                            </dd>
                          </div>
                          <div>
                            <dt>{ar ? "النتيجة" : "Outcome"}</dt>
                            <dd>
                              {state.selectedPrivacyRequest.outcome ??
                                (ar ? "غير محسومة" : "Pending")}
                            </dd>
                          </div>
                          <div>
                            <dt>{ar ? "تاريخ التقديم" : "Submitted"}</dt>
                            <dd>
                              <time
                                dateTime={
                                  state.selectedPrivacyRequest.submittedAt
                                }
                              >
                                {formatRiyadhInstant(
                                  state.selectedPrivacyRequest.submittedAt,
                                  locale,
                                )}
                              </time>
                            </dd>
                          </div>
                        </dl>
                        {canManagePrivacy &&
                        isOpenPrivacyRequest(
                          state.selectedPrivacyRequest.status,
                        ) ? (
                          <form
                            onSubmit={(event) => {
                              event.preventDefault();
                              const request = state.selectedPrivacyRequest;
                              if (
                                request === null ||
                                !privacyAudit ||
                                privacyReason.trim().length < 3 ||
                                onResolvePrivacy === undefined
                              ) {
                                return;
                              }
                              setPrivacyError(false);
                              void onResolvePrivacy(
                                request.id,
                                privacyOutcome,
                                privacyReason,
                                privacyNotes,
                                request.version,
                              )
                                .then(() => {
                                  setPrivacyReason("");
                                  setPrivacyNotes("");
                                  setPrivacyAudit(false);
                                })
                                .catch(() => {
                                  setPrivacyError(true);
                                });
                            }}
                          >
                            <fieldset disabled={busy}>
                              <legend>
                                {ar ? "حل الطلب" : "Resolve request"}
                              </legend>
                              <label>
                                {ar ? "النتيجة المعتمدة" : "Approved outcome"}
                                <select
                                  onChange={(event) => {
                                    setPrivacyOutcome(
                                      event.currentTarget
                                        .value as PrivacyRequestOutcome,
                                    );
                                  }}
                                  value={privacyOutcome}
                                >
                                  {(["COMPLETED", "REJECTED"] as const).map(
                                    (outcome) => (
                                      <option key={outcome} value={outcome}>
                                        {operationalValueLabel(outcome, ar)}
                                      </option>
                                    ),
                                  )}
                                </select>
                              </label>
                              <label>
                                {ar ? "السبب" : "Reason"}
                                <textarea
                                  minLength={3}
                                  onChange={(event) => {
                                    setPrivacyReason(event.currentTarget.value);
                                  }}
                                  required
                                  value={privacyReason}
                                />
                              </label>
                              <label>
                                {ar ? "ملاحظات الحل" : "Resolution notes"}
                                <textarea
                                  onChange={(event) => {
                                    setPrivacyNotes(event.currentTarget.value);
                                  }}
                                  value={privacyNotes}
                                />
                              </label>
                              <label>
                                <input
                                  checked={privacyAudit}
                                  onChange={(event) => {
                                    setPrivacyAudit(
                                      event.currentTarget.checked,
                                    );
                                  }}
                                  type="checkbox"
                                />
                                {ar
                                  ? "أقر بأن هذا الإجراء يُسجل في التدقيق"
                                  : "I acknowledge this action is audited"}
                              </label>
                              <button
                                disabled={
                                  !privacyAudit ||
                                  privacyReason.trim().length < 3
                                }
                                type="submit"
                              >
                                {ar ? "تأكيد الحل" : "Confirm resolve"}
                              </button>
                            </fieldset>
                          </form>
                        ) : null}
                        {privacyError ? (
                          <p role="alert">
                            {ar
                              ? "تعذر حل طلب الخصوصية"
                              : "Privacy request could not be resolved"}
                          </p>
                        ) : null}
                      </article>
                    ) : null}
                  </div>
                )
              ) : null}
            </div>
          </>
        ) : (
          <p>
            {state.kind === "disabled"
              ? ar
                ? "عقد ملف العميل الكامل والسجل وإجراءات الحالة غير مكتمل."
                : "The complete customer profile, history, and status-action contract is incomplete."
              : ar
                ? "تعذر عرض تفاصيل العميل."
                : "Customer detail is not available in this state."}
          </p>
        )}
      </section>
    </section>
  );
}

function CustomerSectionHeader({
  ar,
  count,
  section,
}: {
  readonly ar: boolean;
  readonly count: number | null;
  readonly section: CustomerDetailSection;
}) {
  const descriptions = {
    profile: [
      "الهوية والحالة وبيانات التواصل المسجلة.",
      "Identity, account status, and registered contact information.",
    ],
    addresses: [
      "العناوين المحفوظة والحل النظامي وقابلية خدمة الفروع.",
      "Saved locations, canonical resolution, and outlet serviceability.",
    ],
    orders: [
      "سجل الطلبات مع الحالة والقيمة وتاريخ الإنشاء.",
      "Order history with status, value, and creation date.",
    ],
    complaints: [
      "سجل الشكاوى وحالتها ومسار المتابعة.",
      "Complaint history, current status, and follow-up access.",
    ],
    ratings: [
      "التقييمات المنشورة والمعلقة وإجراءات الإشراف المتاحة.",
      "Published and pending ratings with available moderation actions.",
    ],
    loyalty: [
      "رصيد النقاط وحالة مطابقة السجل والتعديلات المصرح بها.",
      "Points balance, ledger reconciliation, and authorized adjustments.",
    ],
    wallet: [
      "الرصيد المالي وحالة المطابقة وإجراءات التعديل الآمنة.",
      "Financial balance, reconciliation state, and controlled adjustments.",
    ],
    privacy: [
      "طلبات الخصوصية ونتائجها وإجراءات الحل الخاضعة للتدقيق.",
      "Privacy requests, outcomes, and audited resolution controls.",
    ],
  } as const;
  const icons = {
    profile: "◉",
    addresses: "⌂",
    orders: "≡",
    complaints: "!",
    ratings: "★",
    loyalty: "◆",
    wallet: "▣",
    privacy: "◈",
  } as const;
  return (
    <header className="customer-section-header">
      <span aria-hidden="true" className="customer-section-header__icon">
        {icons[section]}
      </span>
      <div>
        <span className="customer-section-header__eyebrow">
          {ar ? "مساحة العميل" : "Customer workspace"}
        </span>
        <h2>{sectionLabel(section, ar)}</h2>
        <p>{descriptions[section][ar ? 0 : 1]}</p>
      </div>
      {count === null ? null : (
        <span className="customer-section-header__count">
          <strong>{count}</strong>
          <small>{ar ? "سجل" : count === 1 ? "record" : "records"}</small>
        </span>
      )}
    </header>
  );
}

function sectionCount(
  state: Extract<CustomerDetailState, { kind: "success" }>,
  section: CustomerDetailSection,
): number | null {
  if (section === "addresses") {
    return state.addressesState === "success"
      ? (state.addresses?.length ?? 0)
      : null;
  }
  if (section === "orders" || section === "complaints" || section === "ratings")
    return state.records.length;
  if (section === "privacy") return state.privacyRequests.length;
  return null;
}

function customerRecordDetails(
  record: Readonly<Record<string, unknown>>,
  section: "orders" | "complaints",
  locale: "ar" | "en",
): readonly { readonly label: string; readonly value: string }[] {
  const ar = locale === "ar";
  const details: { label: string; value: string }[] = [];
  const createdAt = displayValue(record["createdAt"]);
  if (createdAt !== "") {
    details.push({
      label: ar ? "تاريخ الإنشاء" : "Created",
      value: formatRiyadhInstant(parseUtcInstant(createdAt), locale),
    });
  }
  if (section === "orders") {
    const total = displayValue(record["total"]);
    const currency = displayValue(record["currency"]);
    if (total !== "" && currency !== "") {
      details.unshift({
        label: ar ? "الإجمالي" : "Total",
        value: formatCurrencyAmount(total, currency, locale),
      });
    }
  }
  return details;
}

function ServiceabilityReasoning({
  locale,
  value,
}: {
  readonly locale: "ar" | "en";
  readonly value: ServiceabilityAssessment;
}) {
  const ar = locale === "ar";
  return (
    <section
      aria-label={ar ? "سبب قابلية الخدمة" : "Serviceability reasoning"}
      className="customer-serviceability-result"
    >
      <p role="status">
        {value.deliverable
          ? ar
            ? "قابل للتوصيل"
            : "Deliverable"
          : ar
            ? "غير قابل للتوصيل"
            : "Not deliverable"}{" "}
        · <bdi>{value.reasonCode}</bdi>
      </p>
      <dl>
        <dt>{ar ? "الحل النظامي نشط" : "Canonical pair active"}</dt>
        <dd>{String(value.canonicalPairActive)}</dd>
        <dt>{ar ? "تطابق المدينة/الحي" : "City/neighborhood match"}</dt>
        <dd>
          {String(value.cityMatched)} / {String(value.neighborhoodMatched)}
        </dd>
        <dt>{ar ? "منطقة الخدمة" : "Service area"}</dt>
        <dd>
          {(ar
            ? value.matchedServiceAreaNameAr
            : value.matchedServiceAreaNameEn) ?? "—"}{" "}
          · <bdi>{value.matchedServiceAreaId ?? "—"}</bdi>
        </dd>
        <dt>{ar ? "نوع التغطية" : "Coverage type"}</dt>
        <dd>{value.matchedAreaType ?? "—"}</dd>
        <dt>{ar ? "الهندسة" : "Geometry"}</dt>
        <dd>
          {value.matchedAreaType === "POLYGON"
            ? `${ar ? "مضلع" : "Polygon"}: ${String(value.polygonConfigured)}`
            : value.matchedAreaType === "RADIUS"
              ? `${ar ? "نصف القطر" : "Radius"}: ${value.radiusKm ?? "—"} km @ ${value.centerLatitude ?? "—"}, ${value.centerLongitude ?? "—"}`
              : String(value.geometryMatched)}
        </dd>
        <dt>{ar ? "الإحداثيات" : "Coordinates"}</dt>
        <dd>
          <bdi>
            {value.latitude ?? "—"}, {value.longitude ?? "—"}
          </bdi>
        </dd>
      </dl>
    </section>
  );
}

function ratingActionLabel(action: RatingModerationAction, ar: boolean) {
  const labels = {
    PUBLISH: ["نشر", "Publish"],
    HIDE: ["إخفاء", "Hide"],
    REJECT: ["رفض", "Reject"],
  } as const;
  return labels[action][ar ? 0 : 1];
}

function displayValue(value: unknown, fallback = ""): string {
  return typeof value === "string" || typeof value === "number"
    ? String(value)
    : fallback;
}

function sectionLabel(section: CustomerDetailSection, ar: boolean): string {
  const labels = {
    profile: ["الملف", "Profile"],
    addresses: ["العناوين", "Addresses"],
    orders: ["الطلبات", "Orders"],
    complaints: ["الشكاوى", "Complaints"],
    ratings: ["التقييمات", "Ratings"],
    loyalty: ["الولاء", "Loyalty"],
    wallet: ["المحفظة", "Wallet"],
    privacy: ["الخصوصية", "Privacy"],
  } as const;
  return labels[section][ar ? 0 : 1];
}

function addressLoadErrorMessage(
  kind: Extract<CustomerDetailState, { kind: "success" }>["addressesState"],
  ar: boolean,
): string {
  const messages = {
    idle: ["جارٍ تحميل العناوين", "Loading addresses"],
    loading: ["جارٍ تحميل العناوين", "Loading addresses"],
    success: ["تم تحميل العناوين", "Addresses loaded"],
    validation: [
      "تعذر قراءة استجابة العناوين من الخدمة.",
      "The address service returned an invalid response.",
    ],
    conflict: [
      "تغيرت بيانات العناوين أثناء التحميل. أعد المحاولة.",
      "Address data changed while loading. Please retry.",
    ],
    "rate-limited": [
      "طلبات كثيرة على خدمة العناوين. حاول مرة أخرى بعد قليل.",
      "The address service is receiving too many requests. Try again shortly.",
    ],
    "not-found": [
      "تعذر العثور على عناوين هذا العميل.",
      "The customer address resource could not be found.",
    ],
    "integration-error": [
      "تعذر تحميل عناوين العميل من الخدمة.",
      "Customer addresses could not be loaded from the service.",
    ],
    offline: [
      "لا يمكن تحميل العناوين أثناء عدم الاتصال.",
      "Addresses cannot be loaded while offline.",
    ],
    "permission-limited": [
      "ليست لديك صلاحية تحميل عناوين هذا العميل.",
      "You do not have permission to load this customer's addresses.",
    ],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function stateMessage(kind: CustomerDetailState["kind"], ar: boolean): string {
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
    success: ["بيانات العميل", "Customer information"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

export default CustomerDetailPage;
