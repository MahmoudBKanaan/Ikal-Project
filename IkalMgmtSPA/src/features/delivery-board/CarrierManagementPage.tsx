import { useState, type SyntheticEvent } from "react";
import { HttpTransportError } from "@shared/api/client/transport-state";
import type { BackendResourceState } from "@shared/api/use-backend-resource";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import { requestConfirmation } from "@shared/ui/confirmation-flow";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
import {
  carrierVehicleTypes,
  type CarrierAssignmentPolicyViewModel,
  type CourierViewModel,
  type DeliveryBoardState,
  type DeliveryZoneViewModel,
} from "./model";

export function CarrierManagementPage({
  locale,
  state,
  policyState,
  canManage = false,
  mutationError = null,
  mutationFailed = false,
  outletId,
  onSave,
  onDelete,
  onSavePolicy,
  onRetry,
}: {
  readonly locale: "ar" | "en";
  readonly state: DeliveryBoardState;
  readonly policyState: BackendResourceState<CarrierAssignmentPolicyViewModel | null>;
  readonly canManage?: boolean;
  readonly mutationError?: unknown;
  readonly mutationFailed?: boolean;
  readonly outletId?: string;
  readonly onSave?: (
    request: Record<string, unknown>,
    id?: string,
  ) => Promise<void>;
  readonly onDelete?: (id: string, version: number) => Promise<void>;
  readonly onSavePolicy?: (request: Record<string, unknown>) => Promise<void>;
  readonly onRetry?: () => void;
}) {
  const ar = locale === "ar";
  const board = state.kind === "success" ? state.board : null;
  const carriers = board?.couriers ?? [];
  const zones = (board?.zones ?? []).filter(
    (zone) => outletId === undefined || zone.outletId === outletId,
  );
  const [createExpanded, setCreateExpanded] = useState(false);
  const [assignmentExpanded, setAssignmentExpanded] = useState(false);
  const canCreate = canManage && onSave !== undefined && outletId !== undefined;
  return (
    <section
      aria-labelledby="carrier-management-title"
      className="carrier-management-page"
    >
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "التوصيل", "إدارة الناقلين"]
            : ["Home", "Delivery", "Carrier management"]
        }
        title={ar ? "إدارة الناقلين" : "Carrier management"}
      />
      <header className="carrier-management-header">
        <div className="carrier-management-heading-copy">
          <h1 id="carrier-management-title">
            {ar ? "إدارة الناقلين" : "Carrier management"}
          </h1>
          <p>
            {ar
              ? "أدر بيانات الناقلين وسعتهم ومناطقهم وقواعد الإسناد وإشعارات واتساب."
              : "Manage carrier details, capacity, zones, assignment rules, and WhatsApp notifications."}
          </p>
          <SpaLink className="carrier-management-back-link" href="/delivery">
            {ar ? "العودة إلى لوحة التوصيل" : "Back to delivery board"}
          </SpaLink>
        </div>
        {canCreate || outletId !== undefined ? (
          <div className="carrier-management-header-actions">
            <button
              aria-controls="carrier-assignment-card"
              aria-expanded={assignmentExpanded}
              className="carrier-management-create-toggle carrier-assignment-toggle"
              onClick={() => {
                setAssignmentExpanded((expanded) => !expanded);
              }}
              type="button"
            >
              <span aria-hidden="true">{assignmentExpanded ? "−" : "+"}</span>
              {assignmentExpanded
                ? ar
                  ? "إغلاق قواعد الإسناد"
                  : "Close assignment rules"
                : ar
                  ? "قواعد الإسناد التلقائي"
                  : "Automatic assignment rules"}
            </button>
            {canCreate ? (
              <button
                aria-controls="carrier-create-card"
                aria-expanded={createExpanded}
                className="carrier-management-create-toggle"
                onClick={() => {
                  setCreateExpanded((expanded) => !expanded);
                }}
                type="button"
              >
                <span aria-hidden="true">{createExpanded ? "−" : "+"}</span>
                {createExpanded
                  ? ar
                    ? "إغلاق النموذج"
                    : "Close form"
                  : ar
                    ? "إضافة ناقل"
                    : "Add carrier"}
              </button>
            ) : null}
          </div>
        ) : null}
      </header>

      {mutationFailed ? (
        <CarrierMutationAlert ar={ar} error={mutationError} />
      ) : null}

      {canManage &&
      onSave !== undefined &&
      outletId !== undefined &&
      createExpanded ? (
        <CarrierForm
          ar={ar}
          id="carrier-create-card"
          legend={ar ? "إضافة ناقل جديد" : "Add a new carrier"}
          outletId={outletId}
          onSubmit={(request) => onSave(request)}
          zones={zones}
        />
      ) : null}

      {outletId === undefined ? (
        <p role="alert">
          {ar
            ? "اختر فرعًا لإدارة الناقلين وقواعد الإسناد."
            : "Select an outlet to manage carriers and assignment rules."}
        </p>
      ) : assignmentExpanded ? (
        <AssignmentPolicyCard
          ar={ar}
          canManage={canManage}
          outletId={outletId}
          policyState={policyState}
          {...(onSavePolicy === undefined ? {} : { onSave: onSavePolicy })}
        />
      ) : null}

      {state.kind === "loading" || state.kind === "submitting" ? (
        <p aria-live="polite" role="status">
          {ar ? "جارٍ تحميل الناقلين" : "Loading carriers"}
        </p>
      ) : state.kind !== "success" && state.kind !== "empty" ? (
        <div aria-live="polite">
          <p role="alert">{carrierStateMessage(state.kind, ar)}</p>
          {retryable(state.kind) && onRetry !== undefined ? (
            <button onClick={onRetry} type="button">
              {ar ? "إعادة المحاولة" : "Try again"}
            </button>
          ) : null}
        </div>
      ) : (
        <section aria-labelledby="carrier-list-title">
          <h2 id="carrier-list-title">{ar ? "الناقلون" : "Carriers"}</h2>
          {carriers.length === 0 ? (
            <p>
              {ar
                ? "لا يوجد ناقلون لهذا الفرع."
                : "No carriers for this outlet."}
            </p>
          ) : (
            <div className="carrier-management-list">
              {carriers.map((carrier) => (
                <CarrierCard
                  ar={ar}
                  canManage={canManage}
                  carrier={carrier}
                  key={carrier.id}
                  zones={zones}
                  {...(onSave === undefined ? {} : { onSave })}
                  {...(onDelete === undefined ? {} : { onDelete })}
                />
              ))}
            </div>
          )}
        </section>
      )}
    </section>
  );
}

function AssignmentPolicyCard({
  ar,
  canManage,
  outletId,
  policyState,
  onSave,
}: {
  readonly ar: boolean;
  readonly canManage: boolean;
  readonly outletId: string;
  readonly policyState: BackendResourceState<CarrierAssignmentPolicyViewModel | null>;
  readonly onSave?: (request: Record<string, unknown>) => Promise<void>;
}) {
  if (policyState.kind === "loading")
    return (
      <p role="status">
        {ar ? "جارٍ تحميل قواعد الإسناد" : "Loading assignment rules"}
      </p>
    );
  if (policyState.kind !== "success" || policyState.value === null)
    return (
      <p role="alert">
        {ar
          ? "تعذر تحميل قواعد الإسناد"
          : "Assignment rules could not be loaded"}
      </p>
    );
  const policy = policyState.value;
  return (
    <form
      className="carrier-assignment-card"
      id="carrier-assignment-card"
      onSubmit={(event: SyntheticEvent<HTMLFormElement>) => {
        event.preventDefault();
        if (onSave === undefined) return;
        const data = new FormData(event.currentTarget);
        void onSave({
          outletId,
          autoAssignmentEnabled: data.has("autoAssignmentEnabled"),
          selectionStrategy: field(data, "selectionStrategy"),
          whatsappEnabled: data.has("whatsappEnabled"),
          messageLocale: field(data, "messageLocale"),
          version: policy.version,
        });
      }}
    >
      <header className="carrier-section-heading">
        <span aria-hidden="true" className="carrier-section-icon">
          ↗
        </span>
        <div>
          <h2>
            {ar ? "قواعد الإسناد التلقائي" : "Automatic assignment rules"}
          </h2>
          <p>
            {ar
              ? "حدد كيفية اختيار الناقل وإرسال تفاصيل المهمة."
              : "Control how carriers are selected and notified."}
          </p>
        </div>
      </header>
      <fieldset className="carrier-assignment-fields" disabled={!canManage}>
        <section className="carrier-assignment-group">
          <header className="carrier-assignment-group-heading">
            <span aria-hidden="true">01</span>
            <div>
              <h3>{ar ? "اختيار الناقل" : "Carrier selection"}</h3>
              <p>
                {ar
                  ? "تحكم في تفعيل الإسناد وكيفية ترتيب الناقلين."
                  : "Choose whether assignments run automatically and how carriers are ranked."}
              </p>
            </div>
          </header>
          <label className="carrier-switch-row">
            <span>
              {ar ? "تفعيل الإسناد التلقائي" : "Enable automatic assignment"}
            </span>
            <span className="carrier-switch-control">
              <input
                className="carrier-switch-input"
                defaultChecked={policy.autoAssignmentEnabled}
                name="autoAssignmentEnabled"
                role="switch"
                type="checkbox"
              />
              <span aria-hidden="true" className="carrier-switch-track">
                <span className="carrier-switch-thumb" />
              </span>
            </span>
          </label>
          <label className="carrier-select-field">
            <span>{ar ? "معيار الاختيار" : "Selection strategy"}</span>
            <select
              defaultValue={policy.selectionStrategy}
              name="selectionStrategy"
            >
              <option value="LEAST_ACTIVE_THEN_PRIORITY">
                {ar ? "أقل حمل ثم الأولوية" : "Least active, then priority"}
              </option>
              <option value="PRIORITY_THEN_LEAST_ACTIVE">
                {ar ? "الأولوية ثم أقل حمل" : "Priority, then least active"}
              </option>
            </select>
          </label>
        </section>
        <section className="carrier-assignment-group">
          <header className="carrier-assignment-group-heading">
            <span aria-hidden="true">02</span>
            <div>
              <h3>{ar ? "إشعارات واتساب" : "WhatsApp notifications"}</h3>
              <p>
                {ar
                  ? "حدد ما إذا كانت تفاصيل المهمة سترسل إلى الناقل ولغة الرسالة."
                  : "Control task notifications and the language sent to the carrier."}
              </p>
            </div>
          </header>
          <label className="carrier-switch-row">
            <span>
              {ar
                ? "إرسال تفاصيل التوصيل عبر واتساب"
                : "Send delivery details through WhatsApp"}
            </span>
            <span className="carrier-switch-control">
              <input
                className="carrier-switch-input"
                defaultChecked={policy.whatsappEnabled}
                name="whatsappEnabled"
                role="switch"
                type="checkbox"
              />
              <span aria-hidden="true" className="carrier-switch-track">
                <span className="carrier-switch-thumb" />
              </span>
            </span>
          </label>
          <label className="carrier-select-field">
            <span>{ar ? "لغة رسالة واتساب" : "WhatsApp message language"}</span>
            <select defaultValue={policy.messageLocale} name="messageLocale">
              <option value="ar">العربية</option>
              <option value="en">English</option>
            </select>
          </label>
        </section>
        {canManage && onSave !== undefined ? (
          <div className="carrier-assignment-actions">
            <p>
              {ar
                ? "سيتم تطبيق هذه القواعد على مهام التوصيل الجديدة."
                : "These rules apply to new delivery assignments."}
            </p>
            <button className="carrier-primary-button" type="submit">
              {ar ? "حفظ القواعد" : "Save rules"}
            </button>
          </div>
        ) : null}
      </fieldset>
    </form>
  );
}

function CarrierMutationAlert({
  ar,
  error,
}: {
  readonly ar: boolean;
  readonly error: unknown;
}) {
  const failure = describeCarrierMutationFailure(error, ar);
  return (
    <div className="carrier-mutation-error" role="alert">
      <strong>{failure.message}</strong>
      {failure.fieldErrors.length > 0 ? (
        <ul>
          {failure.fieldErrors.map((message) => (
            <li key={message}>{message}</li>
          ))}
        </ul>
      ) : null}
    </div>
  );
}

function describeCarrierMutationFailure(
  error: unknown,
  ar: boolean,
): {
  readonly message: string;
  readonly fieldErrors: readonly string[];
} {
  if (error instanceof HttpTransportError) {
    const apiError = error.state.apiError;
    if (apiError !== null) {
      return {
        message:
          ar && apiError.messageAr !== null
            ? apiError.messageAr
            : apiError.message,
        fieldErrors: apiError.fieldErrors.map((fieldError) => {
          const label = carrierFieldLabel(fieldError.field, ar);
          return `${label}: ${fieldError.message}`;
        }),
      };
    }
    const messages: Record<
      HttpTransportError["state"]["kind"],
      readonly [string, string]
    > = {
      unauthenticated: [
        "انتهت الجلسة. سجّل الدخول ثم أعد المحاولة.",
        "Your session has expired. Sign in and try again.",
      ],
      "permission-denied": [
        "ليس لديك صلاحية لإدارة الناقلين في هذا الفرع.",
        "You do not have permission to manage carriers for this outlet.",
      ],
      "not-found-or-concealed": [
        "تعذر العثور على الفرع أو أحد السجلات المحددة.",
        "The outlet or one of the selected records could not be found.",
      ],
      conflict: [
        "تتعارض البيانات مع ناقل موجود أو تم تعديلها. حدّث الصفحة وتحقق من الرمز ورقم واتساب.",
        "The data conflicts with an existing or recently changed carrier. Refresh and check the code and WhatsApp number.",
      ],
      validation: [
        "بعض بيانات الناقل غير صالحة. راجع الحقول وأعد المحاولة.",
        "Some carrier details are invalid. Review the fields and try again.",
      ],
      "rate-limited": [
        "تمت محاولات كثيرة. انتظر قليلًا ثم أعد المحاولة.",
        "Too many attempts were made. Wait briefly and try again.",
      ],
      "server-error": [
        "حدث خطأ في الخادم أثناء حفظ الناقل.",
        "The server encountered an error while saving the carrier.",
      ],
      offline: [
        "تعذر الاتصال بالخادم. تحقق من الشبكة ثم أعد المحاولة.",
        "The server could not be reached. Check the connection and try again.",
      ],
      timeout: [
        "استغرق حفظ الناقل وقتًا طويلًا. تحقق من قائمة الناقلين قبل إعادة المحاولة.",
        "Saving the carrier timed out. Check the carrier list before trying again.",
      ],
      cancelled: ["تم إلغاء عملية الحفظ.", "The save operation was cancelled."],
      "contract-error": [
        "أرسل الخادم استجابة غير متوقعة. تحقق من القيم المدخلة وأعد المحاولة.",
        "The server returned an unexpected response. Check the entered values and try again.",
      ],
    };
    return { message: messages[error.state.kind][ar ? 0 : 1], fieldErrors: [] };
  }
  return {
    message: ar
      ? "تعذر حفظ التغيير. راجع البيانات وأعد المحاولة."
      : "The change could not be saved. Check the data and try again.",
    fieldErrors: [],
  };
}

function carrierFieldLabel(field: string, ar: boolean): string {
  const labels: Record<string, readonly [string, string]> = {
    code: ["رمز الناقل", "Carrier code"],
    employeeId: ["معرّف الموظف", "Employee ID"],
    userId: ["معرّف المستخدم", "User ID"],
    displayName: ["اسم الناقل", "Carrier name"],
    whatsappNumber: ["رقم واتساب", "WhatsApp number"],
    vehicleType: ["نوع المركبة", "Vehicle type"],
    vehicleRegistration: ["رقم المركبة", "Vehicle registration"],
    assignmentPriority: ["أولوية الإسناد", "Assignment priority"],
    maxActiveDeliveries: [
      "الحد الأقصى للتوصيلات النشطة",
      "Maximum active deliveries",
    ],
    eligibleZoneIds: ["مناطق التوصيل", "Delivery zones"],
  };
  return labels[field]?.[ar ? 0 : 1] ?? field;
}

function CarrierCard({
  ar,
  carrier,
  zones,
  canManage,
  onSave,
  onDelete,
}: {
  readonly ar: boolean;
  readonly carrier: CourierViewModel;
  readonly zones: readonly DeliveryZoneViewModel[];
  readonly canManage: boolean;
  readonly onSave?: (
    request: Record<string, unknown>,
    id?: string,
  ) => Promise<void>;
  readonly onDelete?: (id: string, version: number) => Promise<void>;
}) {
  return (
    <article className="carrier-card">
      <header className="carrier-card-header">
        <div className="carrier-card-identity">
          <span aria-hidden="true" className="carrier-avatar">
            {carrier.displayName.trim().charAt(0).toLocaleUpperCase() || "C"}
          </span>
          <div>
            <h3>{carrier.displayName}</h3>
            <p dir="ltr">{carrier.whatsappNumber}</p>
          </div>
        </div>
        <span
          className="carrier-status-chip"
          data-status={carrier.status.toLocaleLowerCase()}
        >
          {operationalValueLabel(carrier.status, ar)}
        </span>
      </header>
      <div className="carrier-card-metrics">
        <div>
          <span>{ar ? "الرمز" : "Code"}</span>
          <strong>{carrier.code}</strong>
        </div>
        <div>
          <span>{ar ? "المركبة" : "Vehicle"}</span>
          <strong>{operationalValueLabel(carrier.vehicleType, ar)}</strong>
        </div>
        <div>
          <span>{ar ? "التوفر" : "Availability"}</span>
          <strong>{operationalValueLabel(carrier.availability, ar)}</strong>
        </div>
        <div>
          <span>{ar ? "التوصيلات" : "Deliveries"}</span>
          <strong>
            {carrier.activeDeliveries}/{carrier.maxActiveDeliveries}{" "}
            {ar ? "نشط" : "active"}
          </strong>
        </div>
      </div>
      <details className="carrier-card-details">
        <summary>
          {ar ? "عرض وتعديل التفاصيل" : "View and edit details"}
        </summary>
        <CarrierForm
          ar={ar}
          carrier={carrier}
          disabled={!canManage}
          legend={
            ar
              ? `تفاصيل ${carrier.displayName}`
              : `${carrier.displayName} details`
          }
          outletId={carrier.outletId}
          zones={zones}
          {...(onSave === undefined
            ? {}
            : { onSubmit: (request) => onSave(request, carrier.id) })}
        />
        {canManage && onDelete !== undefined ? (
          <button
            disabled={carrier.activeDeliveries > 0}
            onClick={() => {
              void requestConfirmation({
                title: ar ? "حذف الناقل" : "Delete carrier",
                consequence: ar
                  ? `سيُحذف الناقل ${carrier.displayName} نهائيًا من هذا الفرع. لا يمكن التراجع عن هذا الإجراء.`
                  : `${carrier.displayName} will be permanently removed from this outlet. This action cannot be undone.`,
                confirmLabel: ar ? "حذف الناقل" : "Delete carrier",
                cancelLabel: ar ? "إلغاء" : "Cancel",
                execute: async () => {
                  await onDelete(carrier.id, carrier.version);
                },
              });
            }}
            type="button"
          >
            {carrier.activeDeliveries > 0
              ? ar
                ? "لا يمكن الحذف أثناء وجود توصيلات نشطة"
                : "Cannot delete with active deliveries"
              : ar
                ? "حذف الناقل"
                : "Delete carrier"}
          </button>
        ) : null}
      </details>
    </article>
  );
}

function CarrierForm({
  ar,
  id,
  legend,
  outletId,
  zones,
  carrier,
  disabled = false,
  onSubmit,
}: {
  readonly ar: boolean;
  readonly id?: string;
  readonly legend: string;
  readonly outletId: string;
  readonly zones: readonly DeliveryZoneViewModel[];
  readonly carrier?: CourierViewModel;
  readonly disabled?: boolean;
  readonly onSubmit?: (request: Record<string, unknown>) => Promise<void>;
}) {
  const create = carrier === undefined;
  return (
    <form
      className={`carrier-management-form ${create ? "carrier-management-create-card" : "carrier-management-edit-form carrier-management-edit-form--inline"}`}
      {...(id === undefined ? {} : { id })}
      onSubmit={(event: SyntheticEvent<HTMLFormElement>) => {
        event.preventDefault();
        if (onSubmit === undefined) return;
        const data = new FormData(event.currentTarget);
        const request: Record<string, unknown> = {
          outletId,
          displayName: field(data, "displayName"),
          whatsappNumber: field(data, "whatsappNumber"),
          vehicleType: field(data, "vehicleType"),
          vehicleRegistration: optionalField(data, "vehicleRegistration"),
          notes: optionalField(data, "notes"),
          autoAssignmentEnabled: data.has("autoAssignmentEnabled"),
          assignmentPriority: Number(field(data, "assignmentPriority")),
          maxActiveDeliveries: Number(field(data, "maxActiveDeliveries")),
          eligibleZoneIds: data.getAll("eligibleZoneIds").map(String),
        };
        if (carrier === undefined) {
          request["code"] = field(data, "code");
          request["employeeId"] = optionalField(data, "employeeId");
          request["userId"] = optionalField(data, "userId");
        } else {
          request["status"] = field(data, "status");
          request["availability"] = field(data, "availability");
          request["version"] = carrier.version;
        }
        void onSubmit(request);
      }}
    >
      <fieldset disabled={disabled}>
        <legend className="carrier-form-legend--visually-hidden">
          {legend}
        </legend>
        <header className="carrier-form-card-heading">
          <h2>{legend}</h2>
          <p>
            {create
              ? ar
                ? "أدخل بيانات الناقل وسعته ومناطق التوصيل المؤهلة."
                : "Enter the carrier, capacity, and eligible delivery-zone details."
              : ar
                ? "حدّث بيانات الناقل وإعدادات التشغيل والتغطية."
                : "Update the carrier's details, operations, and delivery coverage."}
          </p>
        </header>
        <section className="carrier-form-section carrier-form-section--identity">
          <header className="carrier-form-section-heading">
            <span aria-hidden="true">01</span>
            <div>
              <h3>{ar ? "بيانات الناقل" : "Carrier identity"}</h3>
              <p>
                {create
                  ? ar
                    ? "أضف بيانات التعريف والتواصل الأساسية."
                    : "Add the carrier's identification and contact details."
                  : ar
                    ? "حدّث الاسم وبيانات التواصل الأساسية."
                    : "Update the carrier's name and contact details."}
              </p>
            </div>
          </header>
          {carrier === undefined ? (
            <>
              <label className="carrier-form-field">
                <span>{ar ? "الرمز" : "Code"}</span>
                <input
                  aria-label={ar ? "الرمز" : "Code"}
                  maxLength={80}
                  name="code"
                  pattern="[A-Za-z0-9][A-Za-z0-9_-]*"
                  placeholder={ar ? "رمز الناقل" : "Carrier code"}
                  required
                />
              </label>
              <label className="carrier-form-field">
                <span>
                  {ar
                    ? "معرّف UUID للموظف (اختياري)"
                    : "Employee UUID (optional)"}
                </span>
                <input
                  aria-label={
                    ar
                      ? "معرّف UUID للموظف (اختياري)"
                      : "Employee UUID (optional)"
                  }
                  name="employeeId"
                  placeholder={
                    ar
                      ? "معرّف UUID للموظف (اختياري)"
                      : "Employee UUID (optional)"
                  }
                  pattern="[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"
                  title={
                    ar
                      ? "أدخل معرّف UUID صالحًا أو اترك الحقل فارغًا."
                      : "Enter a valid UUID or leave this field empty."
                  }
                  type="text"
                />
              </label>
              <label className="carrier-form-field">
                <span>
                  {ar
                    ? "معرّف UUID للمستخدم (اختياري)"
                    : "User UUID (optional)"}
                </span>
                <input
                  aria-label={
                    ar
                      ? "معرّف UUID للمستخدم (اختياري)"
                      : "User UUID (optional)"
                  }
                  name="userId"
                  placeholder={
                    ar
                      ? "معرّف UUID للمستخدم (اختياري)"
                      : "User UUID (optional)"
                  }
                  pattern="[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"
                  title={
                    ar
                      ? "أدخل معرّف UUID صالحًا أو اترك الحقل فارغًا."
                      : "Enter a valid UUID or leave this field empty."
                  }
                  type="text"
                />
              </label>
            </>
          ) : null}
          <label className="carrier-form-field">
            <span>{ar ? "اسم الناقل" : "Carrier name"}</span>
            <input
              aria-label={ar ? "اسم الناقل" : "Carrier name"}
              defaultValue={carrier?.displayName ?? ""}
              maxLength={255}
              name="displayName"
              placeholder={ar ? "اسم الناقل" : "Carrier name"}
              required
            />
          </label>
          <label className="carrier-form-field">
            <span>
              {ar ? "رقم واتساب الدولي" : "WhatsApp number (international)"}
            </span>
            <input
              aria-label={
                ar ? "رقم واتساب الدولي" : "WhatsApp number (international)"
              }
              defaultValue={carrier?.whatsappNumber ?? ""}
              dir="ltr"
              name="whatsappNumber"
              pattern="\+[1-9][0-9]{7,14}"
              placeholder="+9665XXXXXXXX"
              required
              type="tel"
            />
          </label>
        </section>
        <section className="carrier-form-section carrier-form-section--operations">
          <header className="carrier-form-section-heading">
            <span aria-hidden="true">02</span>
            <div>
              <h3>{ar ? "المركبة والسعة" : "Vehicle and capacity"}</h3>
              <p>
                {create
                  ? ar
                    ? "حدد المركبة وحدود الإسناد التلقائي."
                    : "Configure the vehicle and automatic-assignment capacity."
                  : ar
                    ? "عدّل المركبة والسعة والحالة التشغيلية."
                    : "Adjust the vehicle, capacity, and operational status."}
              </p>
            </div>
          </header>
          <label className="carrier-form-field">
            <span>{ar ? "نوع المركبة" : "Vehicle type"}</span>
            <select
              aria-label={ar ? "نوع المركبة" : "Vehicle type"}
              defaultValue={carrier?.vehicleType ?? ""}
              name="vehicleType"
              required
            >
              {create ? (
                <option disabled value="">
                  {ar ? "اختر نوع المركبة" : "Select vehicle type"}
                </option>
              ) : null}
              {carrierVehicleTypes.map((type) => (
                <option key={type} value={type}>
                  {operationalValueLabel(type, ar)}
                </option>
              ))}
            </select>
          </label>
          <label className="carrier-form-field">
            <span>{ar ? "رقم المركبة" : "Vehicle registration"}</span>
            <input
              aria-label={ar ? "رقم المركبة" : "Vehicle registration"}
              defaultValue={carrier?.vehicleRegistration ?? ""}
              maxLength={50}
              name="vehicleRegistration"
              placeholder={ar ? "رقم المركبة" : "Vehicle registration"}
            />
          </label>
          <label className="carrier-form-field">
            <span>
              {ar
                ? "أولوية الإسناد (الأقل أولًا)"
                : "Assignment priority (lower first)"}
            </span>
            <input
              aria-label={
                ar
                  ? "أولوية الإسناد (الأقل أولًا)"
                  : "Assignment priority (lower first)"
              }
              defaultValue={carrier?.assignmentPriority ?? 100}
              max={1000}
              min={1}
              name="assignmentPriority"
              placeholder={
                ar
                  ? "أولوية الإسناد (الأقل أولًا)"
                  : "Assignment priority (lower first)"
              }
              required
              type="number"
            />
          </label>
          <label className="carrier-form-field">
            <span>
              {ar
                ? "الحد الأقصى للتوصيلات النشطة"
                : "Maximum active deliveries"}
            </span>
            <input
              aria-label={
                ar
                  ? "الحد الأقصى للتوصيلات النشطة"
                  : "Maximum active deliveries"
              }
              defaultValue={carrier?.maxActiveDeliveries ?? 1}
              max={20}
              min={1}
              name="maxActiveDeliveries"
              placeholder={
                ar
                  ? "الحد الأقصى للتوصيلات النشطة"
                  : "Maximum active deliveries"
              }
              required
              type="number"
            />
          </label>
          {carrier !== undefined ? (
            <>
              <label className="carrier-form-field">
                <span>{ar ? "الحالة" : "Status"}</span>
                <select
                  aria-label={ar ? "الحالة" : "Status"}
                  defaultValue={carrier.status}
                  name="status"
                >
                  <option value="ACTIVE">
                    {operationalValueLabel("ACTIVE", ar)}
                  </option>
                  <option value="INACTIVE">
                    {operationalValueLabel("INACTIVE", ar)}
                  </option>
                </select>
              </label>
              <label className="carrier-form-field">
                <span>{ar ? "التوفر" : "Availability"}</span>
                <select
                  aria-label={ar ? "التوفر" : "Availability"}
                  defaultValue={carrier.availability}
                  name="availability"
                >
                  <option value="AVAILABLE">
                    {operationalValueLabel("AVAILABLE", ar)}
                  </option>
                  <option value="ASSIGNED">
                    {operationalValueLabel("ASSIGNED", ar)}
                  </option>
                  <option value="OFFLINE">
                    {operationalValueLabel("OFFLINE", ar)}
                  </option>
                </select>
              </label>
            </>
          ) : null}
          <label className="carrier-checkbox-row">
            <input
              defaultChecked={carrier?.autoAssignmentEnabled ?? true}
              name="autoAssignmentEnabled"
              type="checkbox"
            />
            {ar ? "مؤهل للإسناد التلقائي" : "Eligible for automatic assignment"}
          </label>
        </section>
        <section className="carrier-form-section carrier-form-section--coverage">
          <header className="carrier-form-section-heading">
            <span aria-hidden="true">03</span>
            <div>
              <h3>{ar ? "التغطية والملاحظات" : "Coverage and notes"}</h3>
              <p>
                {create
                  ? ar
                    ? "اختر مناطق التوصيل وأضف أي تعليمات تشغيلية."
                    : "Choose eligible zones and add optional operational notes."
                  : ar
                    ? "حدّث مناطق التوصيل والتعليمات التشغيلية."
                    : "Update delivery zones and optional operational notes."}
              </p>
            </div>
          </header>
          <div
            aria-label={
              ar
                ? "مناطق التوصيل (لا تحديد = جميع المناطق)"
                : "Delivery zones (none = all zones)"
            }
            className="carrier-zone-options"
            role="group"
          >
            <p className="carrier-zone-options-heading">
              {ar
                ? "مناطق التوصيل (لا تحديد = جميع المناطق)"
                : "Delivery zones (none = all zones)"}
            </p>
            {zones.length === 0 ? (
              <p>{ar ? "لا توجد مناطق معرفة." : "No zones are configured."}</p>
            ) : (
              zones.map((zone) => (
                <label key={zone.id}>
                  <input
                    defaultChecked={
                      carrier?.eligibleZoneIds.includes(zone.id) ?? false
                    }
                    name="eligibleZoneIds"
                    type="checkbox"
                    value={zone.id}
                  />
                  <span dir="auto">{ar ? zone.nameAr : zone.nameEn}</span>
                </label>
              ))
            )}
          </div>
          <label className="carrier-management-wide-field carrier-form-field">
            <span>{ar ? "ملاحظات" : "Notes"}</span>
            <textarea
              aria-label={ar ? "ملاحظات" : "Notes"}
              defaultValue={carrier?.notes ?? ""}
              maxLength={1000}
              name="notes"
              placeholder={ar ? "ملاحظات (اختياري)" : "Notes (optional)"}
              rows={3}
            />
          </label>
        </section>
        {!disabled && onSubmit !== undefined ? (
          <div className="carrier-form-actions">
            <p>
              {create
                ? ar
                  ? "راجع البيانات قبل إضافة الناقل إلى هذا الفرع."
                  : "Review the information before adding this carrier to the outlet."
                : ar
                  ? "راجع التغييرات قبل حفظ بيانات الناقل."
                  : "Review the changes before saving this carrier's details."}
            </p>
            <button className="carrier-primary-button" type="submit">
              {carrier === undefined
                ? ar
                  ? "إضافة الناقل"
                  : "Add carrier"
                : ar
                  ? "حفظ التغييرات"
                  : "Save changes"}
            </button>
          </div>
        ) : null}
      </fieldset>
    </form>
  );
}

function carrierStateMessage(
  kind: Exclude<DeliveryBoardState["kind"], "success" | "empty">,
  ar: boolean,
): string {
  if (kind === "permission-limited")
    return ar
      ? "لا تملك صلاحية عرض الناقلين"
      : "Delivery permission is required";
  return ar ? "تعذر تحميل الناقلين" : "Carriers could not be loaded";
}
function retryable(kind: DeliveryBoardState["kind"]): boolean {
  return ["integration-error", "offline", "rate-limited", "conflict"].includes(
    kind,
  );
}
function field(data: FormData, name: string): string {
  const value = data.get(name);
  return typeof value === "string" ? value.trim() : "";
}
function optionalField(data: FormData, name: string): string | null {
  const value = field(data, name);
  return value === "" ? null : value;
}
