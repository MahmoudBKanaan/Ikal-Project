import { useState } from "react";
import { formatRiyadhInstant } from "@shared/api/adapters/date-time";
import type { RatingModerationAction } from "./api";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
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
      <h1 id="customer-detail-title">
        {ar ? "تفاصيل العميل" : "Customer Detail"}
      </h1>
      <section
        aria-busy={busy}
        role={
          state.kind === "validation" ||
          state.kind === "not-found" ||
          state.kind === "integration-error" ||
          state.kind === "permission-limited"
            ? "alert"
            : "status"
        }
      >
        <h2>{stateMessage(state.kind, ar)}</h2>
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
            {selected === "profile" ? (
              <dl className="customer-detail-fields">
                <div>
                  <dt>{ar ? "الاسم" : "Name"}</dt>
                  <dd>{state.customer.fullName}</dd>
                </div>
                <div>
                  <dt>{ar ? "الحالة" : "Status"}</dt>
                  <dd>
                    <bdi>{state.customer.status}</bdi>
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
              state.addressesLoading ? (
                <p>{ar ? "جارٍ تحميل العناوين" : "Loading addresses"}</p>
              ) : state.addresses === null || state.addresses.length === 0 ? (
                <p>{ar ? "لا توجد عناوين" : "No addresses"}</p>
              ) : (
                <ul className="customer-address-list">
                  {state.addresses.map((address) => (
                    <li key={address.id}>
                      <strong>{address.label}</strong>
                      {address.defaultAddress
                        ? ` (${ar ? "افتراضي" : "default"})`
                        : ""}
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
                            : address.canonicalNeighborhoodNameEn) ?? "—"}{" "}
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
                        <div>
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
                              onChange={(event) =>
                                setServiceability({
                                  addressId: address.id,
                                  outletId: event.target.value,
                                  result: null,
                                  busy: false,
                                  error: false,
                                })
                              }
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
                              !serviceability ||
                              serviceability.addressId !== address.id ||
                              !serviceability.outletId ||
                              serviceability.busy
                            }
                            onClick={async () => {
                              if (
                                !serviceability ||
                                serviceability.addressId !== address.id
                              )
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
              )
            ) : null}
            {selected === "orders" || selected === "complaints" ? (
              state.recordsLoading ? (
                <p>{ar ? "جارٍ التحميل" : "Loading"}</p>
              ) : state.records.length === 0 ? (
                <p>{ar ? "لا توجد سجلات" : "No records"}</p>
              ) : (
                <ul>
                  {state.records.map((record, index) => {
                    const id = displayValue(record["id"], String(index));
                    const href = relatedCustomerResourceHref(selected, id);
                    return (
                      <li key={id}>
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
                        {" — "}
                        {displayValue(record["status"])}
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
                      {ar ? "تعذر تنفيذ إجراء التقييم" : "Rating action failed"}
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
                          <strong>
                            {ar ? "التقييم" : "Rating"}:{" "}
                            {displayValue(record["rating"] ?? record["score"])}
                            /5
                          </strong>
                          {" — "}
                          <bdi>{displayValue(record["status"])}</bdi>
                          <p>
                            {displayValue(
                              record["comment"],
                              ar ? "بلا تعليق" : "No comment",
                            )}
                          </p>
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
                <section>
                  <p>
                    {ar ? "رصيد النقاط" : "Points balance"}:{" "}
                    {state.loyalty.pointsBalance}
                  </p>
                  <p>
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
                <section>
                  <p>
                    {ar ? "رصيد المحفظة" : "Wallet balance"}:{" "}
                    {state.wallet.balance} {state.wallet.currency}
                  </p>
                  <p>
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
                <div>
                  <ul>
                    {state.privacyRequests.map((request) => (
                      <li key={request.id}>
                        <button
                          onClick={() => onSelectPrivacyRequest?.(request.id)}
                          type="button"
                        >
                          {request.requestType} — {request.status}
                        </button>
                      </li>
                    ))}
                  </ul>
                  {state.selectedPrivacyRequest ? (
                    <article>
                      <h3>
                        {ar ? "تفاصيل الطلب" : "Request detail"} —{" "}
                        {state.selectedPrivacyRequest.requestType}
                      </h3>
                      <p>
                        {ar ? "الحالة" : "Status"}:{" "}
                        {state.selectedPrivacyRequest.status}
                      </p>
                      <p>
                        {ar ? "النتيجة" : "Outcome"}:{" "}
                        {state.selectedPrivacyRequest.outcome ??
                          (ar ? "غير محسومة" : "Pending")}
                      </p>
                      {canManagePrivacy &&
                      isOpenPrivacyRequest(
                        state.selectedPrivacyRequest.status,
                      ) ? (
                        <form
                          onSubmit={(event) => {
                            event.preventDefault();
                            if (
                              !privacyAudit ||
                              privacyReason.trim().length < 3 ||
                              onResolvePrivacy === undefined
                            ) {
                              return;
                            }
                            setPrivacyError(false);
                            void onResolvePrivacy(
                              state.selectedPrivacyRequest.id,
                              privacyOutcome,
                              privacyReason,
                              privacyNotes,
                              state.selectedPrivacyRequest.version,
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
                                <option value="COMPLETED">COMPLETED</option>
                                <option value="REJECTED">REJECTED</option>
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
                                  setPrivacyAudit(event.currentTarget.checked);
                                }}
                                type="checkbox"
                              />
                              {ar
                                ? "أقر بأن هذا الإجراء يُسجل في التدقيق"
                                : "I acknowledge this action is audited"}
                            </label>
                            <button
                              disabled={
                                !privacyAudit || privacyReason.trim().length < 3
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

function ServiceabilityReasoning({
  locale,
  value,
}: {
  readonly locale: "ar" | "en";
  readonly value: ServiceabilityAssessment;
}) {
  const ar = locale === "ar";
  return (
    <section aria-label={ar ? "سبب قابلية الخدمة" : "Serviceability reasoning"}>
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
