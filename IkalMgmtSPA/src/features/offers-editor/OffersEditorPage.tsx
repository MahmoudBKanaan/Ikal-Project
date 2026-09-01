import { Link } from "react-router-dom";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
import type {
  CampaignViewModel,
  CampaignOptionsViewModel,
  CouponViewModel,
  RedemptionViewModel,
  SimulationViewModel,
} from "./model";
import { offersEditorQueryKey } from "./model";

export type OffersPageState =
  | {
      readonly kind:
        | "loading"
        | "scope-required"
        | "disabled"
        | "integration-error"
        | "permission-limited"
        | "conflict"
        | "validation"
        | "submitting"
        | "rate-limited"
        | "offline";
    }
  | {
      readonly kind: "success";
      readonly campaigns: readonly CampaignViewModel[];
      readonly campaign: CampaignViewModel | null;
      readonly coupons: readonly CouponViewModel[];
      readonly redemptions: readonly RedemptionViewModel[];
      readonly canManage: boolean;
      readonly simulation: SimulationViewModel | null;
      readonly options?: CampaignOptionsViewModel | null;
    };

const localDateTime = (instant: string | null) =>
  instant === null ? "" : instant.slice(0, 16);

export function OffersEditorPage({
  locale,
  scope,
  mode,
  state,
  onSave,
  onPublish,
  onDeactivate,
  onCreateCoupon,
  onCreateBatch,
  onDeactivateCoupon,
  onRetry,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly mode: "list" | "create" | "detail";
  readonly state: OffersPageState;
  readonly onSave?: (data: FormData) => void;
  readonly onPublish?: () => void;
  readonly onDeactivate?: () => void;
  readonly onSimulate?: (data: FormData) => void;
  readonly onCreateCoupon?: (data: FormData) => void;
  readonly onCreateBatch?: (data: FormData) => void;
  readonly onDeactivateCoupon?: (coupon: CouponViewModel) => void;
  readonly onRetry?: () => void;
}) {
  const ar = locale === "ar";
  const campaign = state.kind === "success" ? state.campaign : null;
  const options = state.kind === "success" ? (state.options ?? null) : null;
  const campaignId = campaign?.id ?? null;
  return (
    <section
      aria-labelledby="offers-editor-title"
      className="offers-editor-page"
      data-query-scope={offersEditorQueryKey(scope, campaignId)
        .slice(2)
        .join(":")}
    >
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "التسويق", "العروض"]
            : ["Home", "Marketing", "Offers"]
        }
        title={ar ? "العروض والقسائم" : "Offers and coupons"}
      />
      <header className="offers-editor-header">
        <div className="offers-editor-heading-copy">
          <p className="offers-editor-eyebrow">
            {ar ? "التسويق" : "Marketing"}
          </p>
          <div className="offers-editor-title-row">
            <h1 id="offers-editor-title">
              {ar ? "العروض والقسائم" : "Offers and coupons"}
            </h1>
            {mode === "list" && state.kind === "success" && state.canManage ? (
              <Link
                className="offers-button offers-button--filled offers-editor-primary-action"
                to="/marketing/offers/new"
              >
                {ar ? "إنشاء حملة" : "Create campaign"}
              </Link>
            ) : null}
          </div>
          <p className="offers-editor-supporting-text">
            {mode === "detail"
              ? ar
                ? "راجع إعدادات الحملة وقواعدها وقسائمها من مساحة عمل واحدة."
                : "Review campaign settings, rules, coupons, and publication from one workspace."
              : ar
                ? "أنشئ الحملات وأدر قواعد الخصم والقسائم."
                : "Create campaigns and manage discount rules and coupons."}
          </p>
        </div>
        {campaign === null ? null : (
          <span
            className={`offers-campaign-status offers-campaign-status--${campaign.status.toLowerCase()}`}
          >
            {operationalValueLabel(campaign.status, ar)}
          </span>
        )}
      </header>
      {state.kind !== "success" ? (
        <div aria-live="polite" className="offers-state-card">
          <p
            role={
              state.kind === "loading" || state.kind === "submitting"
                ? "status"
                : "alert"
            }
          >
            {offersStateMessage(state.kind, ar)}
          </p>
          {[
            "integration-error",
            "offline",
            "rate-limited",
            "conflict",
          ].includes(state.kind) && onRetry !== undefined ? (
            <button
              className="offers-button offers-button--filled"
              onClick={onRetry}
              type="button"
            >
              {ar ? "إعادة المحاولة" : "Retry"}
            </button>
          ) : null}
        </div>
      ) : mode === "list" ? (
        <div className="offers-campaign-list-view">
          {state.campaigns.length === 0 ? (
            <p>{ar ? "لا توجد حملات." : "No campaigns."}</p>
          ) : (
            <ul
              className="offers-campaign-list"
              aria-label={ar ? "الحملات" : "Campaigns"}
            >
              {state.campaigns.map((item) => (
                <li key={item.id}>
                  <article
                    className="offers-campaign-card"
                    data-status={item.status}
                  >
                    <header className="offers-campaign-card__header">
                      <div>
                        <p className="offers-campaign-card__code">
                          <bdi>{item.code}</bdi>
                        </p>
                        <h3>
                          <bdi>{ar ? item.titleAr : item.titleEn}</bdi>
                        </h3>
                      </div>
                      <span
                        className={`offers-campaign-status offers-campaign-status--${item.status.toLowerCase()}`}
                      >
                        {operationalValueLabel(item.status, ar)}
                      </span>
                    </header>
                    <p className="offers-campaign-card__description">
                      <bdi>{ar ? item.descriptionAr : item.descriptionEn}</bdi>
                    </p>
                    <dl className="offers-campaign-card__facts">
                      <div>
                        <dt>{ar ? "الخصم" : "Discount"}</dt>
                        <dd>
                          <bdi>
                            {item.discountValue}{" "}
                            {operationalValueLabel(item.discountType, ar)}
                          </bdi>
                        </dd>
                      </div>
                      <div>
                        <dt>{ar ? "الحد الأدنى" : "Minimum subtotal"}</dt>
                        <dd>
                          <bdi>{item.minimumSubtotal}</bdi>
                        </dd>
                      </div>
                      <div>
                        <dt>{ar ? "الجمهور" : "Audience"}</dt>
                        <dd>
                          <bdi>
                            {operationalValueLabel(item.audienceType, ar)}
                          </bdi>
                        </dd>
                      </div>
                      <div>
                        <dt>{ar ? "الأولوية" : "Priority"}</dt>
                        <dd>{item.priority}</dd>
                      </div>
                    </dl>
                    <div
                      aria-label={ar ? "خصائص الحملة" : "Campaign properties"}
                      className="offers-campaign-card__chips"
                    >
                      <span>
                        {item.automaticApply
                          ? ar
                            ? "تطبيق تلقائي"
                            : "Automatic"
                          : ar
                            ? "تطبيق يدوي"
                            : "Manual"}
                      </span>
                      <span>
                        {item.combinable
                          ? ar
                            ? "قابل للدمج"
                            : "Combinable"
                          : ar
                            ? "حصري"
                            : "Exclusive"}
                      </span>
                    </div>
                    <footer className="offers-campaign-card__footer">
                      <time dateTime={item.startsAt}>
                        {ar ? "تاريخ البدء" : "Starts"}:{" "}
                        {item.startsAt.slice(0, 10)}
                      </time>
                      <Link
                        className="offers-campaign-card__action"
                        to={`/marketing/offers/${item.id}`}
                      >
                        {ar ? "عرض الحملة" : "View campaign"}
                        <span aria-hidden="true">{ar ? "←" : "→"}</span>
                      </Link>
                    </footer>
                  </article>
                </li>
              ))}
            </ul>
          )}
        </div>
      ) : (
        <div className="offers-detail-workspace">
          <div className="offers-detail-primary">
            <Link className="offers-back-link" to="/marketing/offers">
              <span aria-hidden="true">{ar ? "←" : "←"}</span>
              {ar ? "العودة إلى الحملات" : "Back to campaigns"}
            </Link>
            <CampaignForm
              campaign={campaign}
              disabled={!state.canManage}
              locale={locale}
              options={options}
              {...(onSave === undefined ? {} : { onSave })}
            />
            {campaign !== null ? (
              <>
                <CouponSection
                  campaign={campaign}
                  coupons={state.coupons}
                  redemptions={state.redemptions}
                  canManage={state.canManage}
                  locale={locale}
                  {...(onCreateCoupon === undefined ? {} : { onCreateCoupon })}
                  {...(onCreateBatch === undefined ? {} : { onCreateBatch })}
                  {...(onDeactivateCoupon === undefined
                    ? {}
                    : { onDeactivateCoupon })}
                />
                <section
                  className="offers-m3-card offers-publication-card"
                  aria-labelledby="publication-title"
                >
                  <h2 id="publication-title">{ar ? "النشر" : "Publication"}</h2>
                  <p className="offers-section-supporting-text">
                    {ar
                      ? "تحكم في حالة ظهور الحملة للعملاء."
                      : "Control whether this campaign is available to customers."}
                  </p>
                  <div className="offers-action-row">
                    {campaign.status === "DRAFT" ? (
                      <button
                        className="offers-button offers-button--filled"
                        disabled={!state.canManage}
                        onClick={onPublish}
                      >
                        {ar ? "مراجعة ونشر" : "Review and publish"}
                      </button>
                    ) : null}
                    {campaign.status !== "ARCHIVED" ? (
                      <button
                        className="offers-button offers-button--danger"
                        disabled={!state.canManage}
                        onClick={onDeactivate}
                      >
                        {ar ? "إلغاء التنشيط" : "Deactivate"}
                      </button>
                    ) : null}
                  </div>
                </section>
              </>
            ) : null}
          </div>
        </div>
      )}
    </section>
  );
}

function CampaignForm({
  campaign,
  disabled,
  locale,
  options,
  onSave,
}: {
  readonly campaign: CampaignViewModel | null;
  readonly disabled: boolean;
  readonly locale: "ar" | "en";
  readonly options: CampaignOptionsViewModel | null;
  readonly onSave?: (data: FormData) => void;
}) {
  const ar = locale === "ar";
  const selectableMenuItems = Array.from(
    new Map(
      [...(options?.menuItems ?? []), ...(campaign?.menuItems ?? [])].map(
        (item) => [item.value, item] as const,
      ),
    ).values(),
  );
  const selectedMenuItemIds =
    campaign?.menuItems.map((item) => item.value) ?? [];
  const menuItemsEditable = campaign === null || campaign.status === "DRAFT";
  return (
    <form
      className="offers-campaign-form offers-m3-card"
      onSubmit={(event) => {
        event.preventDefault();
        onSave?.(new FormData(event.currentTarget));
      }}
    >
      <h2 className="offers-card-title">
        {campaign === null
          ? ar
            ? "حملة جديدة"
            : "New campaign"
          : ar
            ? "تفاصيل الحملة"
            : "Campaign details"}
      </h2>
      <p className="offers-section-supporting-text">
        {ar
          ? "نظّم هوية الحملة والخصم والجمهور والمدة في الأقسام أدناه."
          : "Configure identity, discount behavior, audience, and timing below."}
      </p>
      <fieldset
        className="offers-campaign-fieldset"
        aria-labelledby="campaign-definition-title"
        disabled={
          disabled || (campaign !== null && campaign.status !== "DRAFT")
        }
      >
        <legend className="visually-hidden">
          {ar ? "تعريف الحملة" : "Campaign definition"}
        </legend>
        <header className="offers-campaign-definition-header">
          <span aria-hidden="true">01</span>
          <div>
            <h3 id="campaign-definition-title">
              {ar ? "تعريف الحملة" : "Campaign definition"}
            </h3>
            <p>
              {ar
                ? "أدخل تفاصيل الحملة ونطاقها وقواعد تطبيقها."
                : "Enter the campaign details, scope, and application rules."}
            </p>
          </div>
        </header>
        <section
          className="offers-form-section"
          aria-labelledby="campaign-identity-title"
        >
          <header>
            <h3 id="campaign-identity-title">
              {ar ? "هوية الحملة" : "Campaign identity"}
            </h3>
            <p>
              {ar
                ? "الأسماء والمحتوى الذي يعرّف الحملة."
                : "Names and customer-facing campaign content."}
            </p>
          </header>
          <div className="offers-form-grid">
            <label>
              {ar ? "الرمز" : "Code"}
              <input
                name="code"
                defaultValue={campaign?.code}
                pattern="[A-Za-z0-9_-]{3,80}"
                required
              />
            </label>
            <label>
              {ar ? "العنوان الإنجليزي" : "English title"}
              <input name="titleEn" defaultValue={campaign?.titleEn} required />
            </label>
            <label>
              {ar ? "العنوان العربي" : "Arabic title"}
              <input
                name="titleAr"
                defaultValue={campaign?.titleAr}
                dir="rtl"
                required
              />
            </label>
            <label>
              {ar ? "الوصف الإنجليزي" : "English description"}
              <textarea
                name="descriptionEn"
                defaultValue={campaign?.descriptionEn}
                required
              />
            </label>
            <label>
              {ar ? "الوصف العربي" : "Arabic description"}
              <textarea
                name="descriptionAr"
                defaultValue={campaign?.descriptionAr}
                dir="rtl"
                required
              />
            </label>
          </div>
        </section>
        <section
          className="offers-form-section"
          aria-labelledby="campaign-discount-title"
        >
          <header>
            <h3 id="campaign-discount-title">
              {ar ? "سلوك الخصم" : "Discount behavior"}
            </h3>
            <p>
              {ar
                ? "حدّد طريقة حساب الخصم وأولوية تطبيقه."
                : "Define how the discount is calculated and prioritized."}
            </p>
          </header>
          <div className="offers-form-grid">
            <label>
              {ar ? "نوع العرض" : "Promotion type"}
              <select
                name="promotionType"
                defaultValue={campaign?.promotionType ?? "ORDER_DISCOUNT"}
              >
                <option value="ORDER_DISCOUNT">
                  {operationalValueLabel("ORDER_DISCOUNT", ar)}
                </option>
                <option value="ITEM_DISCOUNT">
                  {operationalValueLabel("ITEM_DISCOUNT", ar)}
                </option>
                <option value="FIXED_ITEM_PRICE">
                  {operationalValueLabel("FIXED_ITEM_PRICE", ar)}
                </option>
                <option value="FREE_DELIVERY">
                  {operationalValueLabel("FREE_DELIVERY", ar)}
                </option>
              </select>
            </label>
            <label>
              {ar ? "نوع الخصم" : "Discount type"}
              <select
                name="discountType"
                defaultValue={campaign?.discountType ?? "PERCENTAGE"}
              >
                <option value="PERCENTAGE">
                  {operationalValueLabel("PERCENTAGE", ar)}
                </option>
                <option value="FIXED_AMOUNT">
                  {operationalValueLabel("FIXED_AMOUNT", ar)}
                </option>
                <option value="FIXED_ITEM_PRICE">
                  {operationalValueLabel("FIXED_ITEM_PRICE", ar)}
                </option>
              </select>
            </label>
            <label>
              {ar ? "قيمة الخصم" : "Discount value"}
              <input
                name="discountValue"
                inputMode="decimal"
                defaultValue={campaign?.discountValue ?? "10.0000"}
                required
              />
            </label>
            <label>
              {ar ? "الحد الأدنى" : "Minimum subtotal"}
              <input
                name="minimumSubtotal"
                inputMode="decimal"
                defaultValue={campaign?.minimumSubtotal ?? "0.0000"}
                required
              />
            </label>
            <label>
              {ar ? "الأولوية" : "Priority"}
              <input
                name="priority"
                type="number"
                min="0"
                defaultValue={campaign?.priority ?? 100}
                required
              />
            </label>
            <label>
              <input
                name="combinable"
                type="checkbox"
                defaultChecked={campaign?.combinable}
              />
              {ar ? "قابل للدمج" : "Combinable"}
            </label>
            <label>
              <input
                name="automaticApply"
                type="checkbox"
                defaultChecked={campaign?.automaticApply}
              />
              {ar ? "تطبيق تلقائي" : "Automatic apply"}
            </label>
          </div>
        </section>
        <section
          className="offers-form-section"
          aria-labelledby="campaign-audience-title"
        >
          <header>
            <h3 id="campaign-audience-title">
              {ar ? "النطاق والجمهور" : "Scope and audience"}
            </h3>
            <p>
              {ar
                ? "اربط الحملة بالقناة أو العنصر والجمهور المناسب."
                : "Connect the campaign to a channel, item, and eligible audience."}
            </p>
          </header>
          <div className="offers-form-grid">
            <label>
              {ar ? "القناة (اختياري)" : "Channel (optional)"}
              {campaign === null ? (
                <select name="salesChannelId" defaultValue="">
                  <option value="">
                    {ar ? "جميع القنوات" : "All channels"}
                  </option>
                  {options?.salesChannels.map((option) => (
                    <option key={option.value} value={option.value}>
                      {option.label[locale]}
                    </option>
                  ))}
                </select>
              ) : (
                <>
                  <input
                    name="salesChannelId"
                    type="hidden"
                    value={campaign.salesChannelId ?? ""}
                  />
                  <input
                    aria-readonly="true"
                    readOnly
                    value={
                      campaign.salesChannelId === null
                        ? ar
                          ? "جميع القنوات"
                          : "All channels"
                        : (campaign.salesChannelName[locale] ??
                          (ar ? "قناة غير متاحة" : "Unavailable channel"))
                    }
                  />
                </>
              )}
            </label>
            <label>
              {ar ? "عناصر القائمة (اختياري)" : "Menu items (optional)"}
              {menuItemsEditable ? (
                <>
                  <select
                    aria-label={
                      ar ? "عناصر القائمة (اختياري)" : "Menu items (optional)"
                    }
                    aria-describedby="campaign-menu-items-help"
                    defaultValue={selectedMenuItemIds}
                    multiple
                    name="menuItemIds"
                    size={Math.min(Math.max(selectableMenuItems.length, 4), 10)}
                  >
                    {selectableMenuItems.map((option) => (
                      <option key={option.value} value={option.value}>
                        {option.label[locale]}
                      </option>
                    ))}
                  </select>
                  <small id="campaign-menu-items-help">
                    {ar
                      ? "اختر عنصراً واحداً أو أكثر. اترك القائمة بلا تحديد لتطبيق الحملة على جميع العناصر."
                      : "Select one or more items. Leave all items unselected to apply the campaign to every item."}
                  </small>
                </>
              ) : (
                <>
                  {campaign.menuItems.map((item) => (
                    <input
                      key={item.value}
                      name="menuItemIds"
                      type="hidden"
                      value={item.value}
                    />
                  ))}
                  <input
                    aria-readonly="true"
                    readOnly
                    value={
                      campaign.menuItems.length === 0
                        ? ar
                          ? "جميع عناصر القائمة"
                          : "All menu items"
                        : campaign.menuItems
                            .map((item) => item.label[locale])
                            .join(", ")
                    }
                  />
                </>
              )}
            </label>
            <label>
              {ar ? "الجمهور" : "Audience"}
              <select
                name="audienceType"
                defaultValue={campaign?.audienceType ?? "ALL_CUSTOMERS"}
              >
                <option value="ALL_CUSTOMERS">
                  {operationalValueLabel("ALL_CUSTOMERS", ar)}
                </option>
                <option value="AUTHENTICATED">
                  {operationalValueLabel("AUTHENTICATED", ar)}
                </option>
                <option value="NEW_CUSTOMERS">
                  {operationalValueLabel("NEW_CUSTOMERS", ar)}
                </option>
                <option value="SEGMENT">
                  {operationalValueLabel("SEGMENT", ar)}
                </option>
              </select>
            </label>
            <label>
              {ar ? "شريحة الجمهور" : "Audience segment"}
              <select
                name="audienceSegmentCode"
                defaultValue={campaign?.audienceSegmentCode ?? ""}
              >
                <option value="">
                  {ar ? "بدون شريحة محددة" : "No specific segment"}
                </option>
                {options?.audienceSegments.map((option) => (
                  <option key={option.value} value={option.value}>
                    {option.label[locale]}
                  </option>
                ))}
              </select>
            </label>
          </div>
        </section>
        <section
          className="offers-form-section"
          aria-labelledby="campaign-rules-title"
        >
          <header>
            <h3 id="campaign-rules-title">
              {ar ? "قواعد الحملة" : "Campaign rules"}
            </h3>
            <p>
              {ar
                ? "راجع شروط التأهل وتأثير العرض."
                : "Review eligibility conditions and offer effects."}
            </p>
          </header>
          <div className="offers-form-grid">
            <label>
              {ar ? "الشروط (JSON)" : "Conditions (JSON)"}
              <textarea
                name="conditions"
                defaultValue={JSON.stringify(campaign?.conditions ?? {})}
                required
              />
            </label>
            <label>
              {ar ? "قواعد التأثير (JSON)" : "Effect rules (JSON)"}
              <textarea
                name="effectRules"
                defaultValue={JSON.stringify(campaign?.effectRules ?? {})}
                required
              />
            </label>
          </div>
        </section>
        <section
          className="offers-form-section"
          aria-labelledby="campaign-schedule-title"
        >
          <header>
            <h3 id="campaign-schedule-title">
              {ar ? "المدة والحدود" : "Schedule and limits"}
            </h3>
            <p>
              {ar
                ? "اضبط فترة الحملة وحدود الاستخدام."
                : "Set the campaign window and redemption limits."}
            </p>
          </header>
          <div className="offers-form-grid">
            <label>
              {ar ? "يبدأ" : "Starts"}
              <input
                name="startsAt"
                type="datetime-local"
                defaultValue={localDateTime(
                  campaign?.startsAt ?? new Date().toISOString(),
                )}
                required
              />
            </label>
            <label>
              {ar ? "ينتهي" : "Ends"}
              <input
                name="endsAt"
                type="datetime-local"
                defaultValue={localDateTime(campaign?.endsAt ?? null)}
              />
            </label>
            <label>
              {ar ? "حد العميل" : "Per-customer limit"}
              <input
                name="perCustomerLimit"
                type="number"
                min="1"
                defaultValue={campaign?.perCustomerLimit ?? ""}
              />
            </label>
            <label>
              {ar ? "الحد الإجمالي" : "Total limit"}
              <input
                name="totalRedemptionLimit"
                type="number"
                min="1"
                defaultValue={campaign?.totalRedemptionLimit ?? ""}
              />
            </label>
          </div>
        </section>
        <div className="offers-form-actions">
          <button className="offers-button offers-button--filled" type="submit">
            {ar ? "حفظ المسودة" : "Save draft"}
          </button>
        </div>
      </fieldset>
    </form>
  );
}

function CouponSection(props: {
  readonly campaign: CampaignViewModel;
  readonly coupons: readonly CouponViewModel[];
  readonly redemptions: readonly RedemptionViewModel[];
  readonly canManage: boolean;
  readonly locale: "ar" | "en";
  readonly onCreateCoupon?: (data: FormData) => void;
  readonly onCreateBatch?: (data: FormData) => void;
  readonly onDeactivateCoupon?: (coupon: CouponViewModel) => void;
}) {
  const ar = props.locale === "ar";
  return (
    <section
      className="offers-coupons-card offers-m3-card"
      aria-labelledby="coupons-title"
    >
      <header className="offers-section-header">
        <div>
          <h2 id="coupons-title">{ar ? "القسائم" : "Coupons"}</h2>
          <p className="offers-section-supporting-text">
            {ar
              ? "أنشئ رمزاً واحداً أو دفعة رموز وتابع استخدامها."
              : "Create a single code or a batch, then monitor redemption activity."}
          </p>
        </div>
        <span className="offers-count-badge">{props.coupons.length}</span>
      </header>
      <div className="offers-coupon-form-grid">
        <form
          className="offers-subcard offers-coupon-form"
          onSubmit={(event) => {
            event.preventDefault();
            props.onCreateCoupon?.(new FormData(event.currentTarget));
          }}
        >
          <h3>{ar ? "قسيمة واحدة" : "Single coupon"}</h3>
          <label>
            {ar ? "الرمز" : "Code"}
            <input name="code" required />
          </label>
          <label>
            {ar ? "يبدأ" : "Starts"}
            <input name="startsAt" type="datetime-local" required />
          </label>
          <label>
            {ar ? "ينتهي" : "Ends"}
            <input name="endsAt" type="datetime-local" />
          </label>
          <label>
            {ar ? "الحد الإجمالي" : "Total limit"}
            <input
              name="totalLimit"
              type="number"
              min="1"
              defaultValue="1"
              required
            />
          </label>
          <label>
            {ar ? "حد العميل" : "Customer limit"}
            <input
              name="customerLimit"
              type="number"
              min="1"
              defaultValue="1"
              required
            />
          </label>
          <button
            className="offers-button offers-button--tonal"
            disabled={!props.canManage}
            type="submit"
          >
            {ar ? "إنشاء قسيمة" : "Create coupon"}
          </button>
        </form>
        <form
          className="offers-subcard offers-coupon-form"
          onSubmit={(event) => {
            event.preventDefault();
            props.onCreateBatch?.(new FormData(event.currentTarget));
          }}
        >
          <h3>{ar ? "دفعة قسائم" : "Coupon batch"}</h3>
          <label>
            {ar ? "رمز الدفعة" : "Batch code"}
            <input name="batchCode" required />
          </label>
          <label>
            {ar ? "البادئة" : "Prefix"}
            <input name="prefix" />
          </label>
          <label>
            {ar ? "الكمية" : "Quantity"}
            <input name="quantity" type="number" min="1" max="10000" required />
          </label>
          <label>
            {ar ? "يبدأ" : "Starts"}
            <input name="startsAt" type="datetime-local" required />
          </label>
          <label>
            {ar ? "ينتهي" : "Ends"}
            <input name="endsAt" type="datetime-local" />
          </label>
          <label>
            {ar ? "الحد الإجمالي لكل قسيمة" : "Total limit per coupon"}
            <input
              name="totalLimit"
              type="number"
              min="1"
              defaultValue="1"
              required
            />
          </label>
          <label>
            {ar ? "حد العميل لكل قسيمة" : "Customer limit per coupon"}
            <input
              name="customerLimit"
              type="number"
              min="1"
              defaultValue="1"
              required
            />
          </label>
          <button
            className="offers-button offers-button--tonal"
            disabled={!props.canManage}
            type="submit"
          >
            {ar ? "إنشاء الدفعة" : "Create batch"}
          </button>
        </form>
      </div>
      <section
        className="offers-coupon-inventory"
        aria-labelledby="coupon-inventory-title"
      >
        <h3 id="coupon-inventory-title">
          {ar ? "الرموز الحالية" : "Current codes"}
        </h3>
        {props.coupons.length === 0 ? (
          <p className="offers-empty-state">
            {ar ? "لا توجد قسائم بعد." : "No coupons yet."}
          </p>
        ) : (
          <ul className="offers-coupon-list">
            {props.coupons.map((coupon) => (
              <li className="offers-coupon-row" key={coupon.id}>
                <bdi>{coupon.code}</bdi> ·{" "}
                {operationalValueLabel(coupon.status, ar)} ·{" "}
                {coupon.redeemedCount}/{coupon.totalRedemptionLimit}{" "}
                {coupon.status === "ACTIVE" ? (
                  <button
                    className="offers-button offers-button--text"
                    disabled={!props.canManage}
                    onClick={() => props.onDeactivateCoupon?.(coupon)}
                  >
                    {ar ? "تعطيل" : "Deactivate"}
                  </button>
                ) : null}
              </li>
            ))}
          </ul>
        )}
      </section>
      <section
        className="offers-redemptions"
        aria-labelledby="redemptions-title"
      >
        <h3 id="redemptions-title">
          {ar ? "عمليات الاسترداد" : "Redemptions"}
        </h3>
        {props.redemptions.length === 0 ? (
          <p className="offers-empty-state">
            {ar ? "لا توجد عمليات استرداد." : "No redemptions."}
          </p>
        ) : (
          <div className="offers-table-container">
            <table className="offers-redemptions-table">
              <thead>
                <tr>
                  <th>{ar ? "القسيمة" : "Coupon"}</th>
                  <th>{ar ? "الطلب" : "Order"}</th>
                  <th>{ar ? "الخصم" : "Discount"}</th>
                  <th>{ar ? "الحالة" : "Status"}</th>
                </tr>
              </thead>
              <tbody>
                {props.redemptions.map((row) => (
                  <tr key={row.id}>
                    <td>
                      <bdi>{row.couponCode}</bdi>
                    </td>
                    <td>
                      <bdi>{row.orderId}</bdi>
                    </td>
                    <td>{row.discountAmount}</td>
                    <td>{operationalValueLabel(row.status, ar)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </section>
  );
}

export default OffersEditorPage;

function offersStateMessage(
  kind: Exclude<OffersPageState["kind"], "success">,
  ar: boolean,
): string {
  const messages: Record<typeof kind, readonly [string, string]> = {
    loading: ["جارٍ تحميل العروض…", "Loading offers…"],
    submitting: ["جارٍ حفظ التغييرات…", "Saving offer changes…"],
    "scope-required": [
      "اختر نطاق علامة تجارية لعرض العروض.",
      "Select a brand scope to view offers.",
    ],
    "permission-limited": [
      "ليست لديك صلاحية لعرض عروض هذه العلامة التجارية.",
      "You do not have permission to view offers for this brand.",
    ],
    offline: [
      "تعذر الوصول إلى خدمة العروض. تحقق من الاتصال ثم أعد المحاولة.",
      "The offers service could not be reached. Check the connection and retry.",
    ],
    "rate-limited": [
      "طلبات كثيرة للعروض. انتظر قليلاً ثم أعد المحاولة.",
      "Too many offer requests. Wait briefly and retry.",
    ],
    conflict: [
      "تم تحديث الحملة على الخادم. أعد تحميل أحدث نسخة.",
      "The campaign changed on the server. Reload the latest version.",
    ],
    validation: [
      "تحقق من بيانات الحملة والقواعد ثم أعد المحاولة.",
      "Check the campaign fields and rules, then try again.",
    ],
    disabled: ["ميزة العروض غير متاحة.", "The offers feature is unavailable."],
    "integration-error": [
      "تعذر التحقق من استجابة خدمة العروض.",
      "The offers service returned an invalid response.",
    ],
  };
  return messages[kind][ar ? 0 : 1];
}
