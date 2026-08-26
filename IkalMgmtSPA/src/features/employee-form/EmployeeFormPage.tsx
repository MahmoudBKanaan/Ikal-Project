import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";

import type { EmployeeFormState, EmployeeFormViewModel } from "./model";
import { parseDateOnly } from "@shared/api/adapters/date-time";
import type { EmployeeRelationshipOptions } from "./relationship-options";
import { EmployeeCreationStepper } from "./EmployeeCreationStepper";
import type {
  EmployeeCreationCommand,
  EmployeeCreationOrchestrationResult,
} from "./orchestration";
import type { UploadLifecycleState } from "@shared/files/upload-flow";

export function EmployeeFormPage({
  employeeId,
  locale,
  mode = "edit",
  relationshipOptions = {
    legalEntities: [],
    brands: [],
    outlets: [],
    departments: [],
    costCentres: [],
    roles: [],
    accessScopes: [],
  },
  scope,
  state = { kind: "disabled" },
  onSave,
  onOrchestrate,
  onUploadDocument,
  orchestrationResult = null,
  submitting = false,
}: {
  readonly employeeId: string;
  readonly locale: "ar" | "en";
  readonly mode?: "create" | "edit";
  readonly relationshipOptions?: EmployeeRelationshipOptions;
  readonly scope: CurrentScope;
  readonly state?: EmployeeFormState;
  readonly onSave?: (employee: EmployeeFormViewModel) => Promise<void>;
  readonly onOrchestrate?: (command: EmployeeCreationCommand) => Promise<void>;
  readonly onUploadDocument?: (
    file: File,
    onState: (state: UploadLifecycleState) => void,
  ) => Promise<string>;
  readonly orchestrationResult?: EmployeeCreationOrchestrationResult | null;
  readonly submitting?: boolean;
}) {
  const ar = locale === "ar";
  const creating = mode === "create";
  void scope;
  return (
    <section
      className="employee-form-page"
      aria-labelledby="employee-form-title"
    >
      <PageMeta
        breadcrumbs={
          ar
            ? [
                "الرئيسية",
                "الموارد البشرية",
                "الموظفون",
                creating ? "إنشاء" : "تعديل",
              ]
            : ["Home", "HR", "Employees", creating ? "Create" : "Edit"]
        }
        title={
          ar
            ? creating
              ? "إنشاء موظف"
              : "تعديل الموظف"
            : creating
              ? "Create employee"
              : "Edit employee"
        }
      />
      <h1 id="employee-form-title">
        {ar
          ? creating
            ? "إنشاء موظف"
            : "تعديل الموظف"
          : creating
            ? "Create employee"
            : "Edit employee"}
      </h1>
      {creating ? null : <bdi dir="auto">{employeeId}</bdi>}
      <section
        aria-busy={state.kind === "loading" || state.kind === "submitting"}
        className="employee-form-state"
        role={isErrorState(state.kind) ? "alert" : "status"}
      >
        <h2>{message(state.kind, ar)}</h2>
        {state.kind === "success" ? (
          creating ? (
            <EmployeeCreationStepper
              canSave={state.canSave}
              employee={state.employee}
              locale={locale}
              {...(onOrchestrate === undefined
                ? {}
                : { onSubmit: onOrchestrate })}
              {...(onUploadDocument === undefined ? {} : { onUploadDocument })}
              options={relationshipOptions}
              result={orchestrationResult}
              submitting={submitting}
            />
          ) : (
            <form
              autoComplete="off"
              onSubmit={(event) => {
                event.preventDefault();
                const data = new FormData(event.currentTarget);
                const optional = (key: string) => {
                  const value = data.get(key);
                  return typeof value === "string" && value !== ""
                    ? value
                    : null;
                };
                const required = (key: string) => {
                  const value = data.get(key);
                  return typeof value === "string" ? value : "";
                };
                void onSave?.({
                  id: state.employee.id,
                  employeeNumber: required("employeeNumber"),
                  fullNameEn: required("fullNameEn"),
                  fullNameAr: required("fullNameAr"),
                  phone: required("phone"),
                  email: optional("email"),
                  hireDate: parseDateOnly(required("hireDate")),
                  legalEntityId: optional("legalEntityId"),
                  brandId: optional("brandId"),
                });
              }}
            >
              <label>
                {ar ? "الرقم الوظيفي" : "Employee number"}
                <input
                  id="employee-number"
                  defaultValue={state.employee.employeeNumber}
                  maxLength={100}
                  name="employeeNumber"
                  readOnly={!creating || !state.canSave}
                  required
                />
              </label>
              <fieldset>
                <legend>{ar ? "الاسم ثنائي اللغة" : "Bilingual name"}</legend>
                <label>
                  الاسم بالعربية
                  <input
                    id="employee-name-ar"
                    defaultValue={state.employee.fullNameAr}
                    dir="rtl"
                    name="fullNameAr"
                    maxLength={255}
                    readOnly={!state.canSave}
                    required
                  />
                </label>
                <label>
                  English name
                  <input
                    id="employee-name-en"
                    defaultValue={state.employee.fullNameEn}
                    dir="ltr"
                    name="fullNameEn"
                    maxLength={255}
                    readOnly={!state.canSave}
                    required
                  />
                </label>
              </fieldset>
              <label>
                {ar ? "الهاتف" : "Phone"}
                <input
                  id="employee-phone"
                  defaultValue={state.employee.phone}
                  dir="ltr"
                  name="phone"
                  maxLength={50}
                  readOnly={!state.canSave}
                  required
                />
              </label>
              <label>
                {ar ? "البريد الإلكتروني" : "Email"}
                <input
                  id="employee-email"
                  defaultValue={state.employee.email ?? ""}
                  dir="ltr"
                  name="email"
                  maxLength={255}
                  readOnly={!state.canSave}
                  type="email"
                />
              </label>
              <label>
                {ar ? "تاريخ التعيين" : "Hire date"}
                <input
                  id="employee-hire-date"
                  defaultValue={state.employee.hireDate}
                  name="hireDate"
                  readOnly={!state.canSave}
                  required
                  type="date"
                />
              </label>
              <label>
                {ar ? "الكيان القانوني" : "Legal entity"}
                <select
                  id="employee-legal-entity"
                  defaultValue={state.employee.legalEntityId ?? ""}
                  disabled={!state.canSave}
                  name="legalEntityId"
                >
                  <option value="">
                    {ar ? "بدون كيان قانوني" : "No legal entity"}
                  </option>
                  {relationshipOptions.legalEntities.map((option) => (
                    <option
                      disabled={!option.active}
                      key={option.id}
                      value={option.id}
                    >
                      {ar ? option.labelAr : option.labelEn}
                    </option>
                  ))}
                </select>
              </label>
              <label>
                {ar ? "العلامة التجارية" : "Brand"}
                <select
                  id="employee-brand"
                  defaultValue={state.employee.brandId ?? ""}
                  disabled={!state.canSave}
                  name="brandId"
                >
                  <option value="">{ar ? "بدون علامة" : "No brand"}</option>
                  {relationshipOptions.brands.map((option) => (
                    <option
                      disabled={!option.active}
                      key={option.id}
                      value={option.id}
                    >
                      {ar ? option.labelAr : option.labelEn}
                    </option>
                  ))}
                </select>
              </label>
              <fieldset>
                <legend>{ar ? "الأقسام" : "Departments"}</legend>
                {relationshipOptions.departments.length === 0 ? (
                  <p>
                    {ar
                      ? "لا توجد أقسام في النطاق الحالي."
                      : "No departments in the current scope."}
                  </p>
                ) : (
                  <ul>
                    {relationshipOptions.departments.map((option) => (
                      <li key={option.id}>
                        {ar ? option.labelAr : option.labelEn}
                      </li>
                    ))}
                  </ul>
                )}
              </fieldset>
              <fieldset>
                <legend>{ar ? "مراكز التكلفة" : "Cost centres"}</legend>
                {relationshipOptions.costCentres.length === 0 ? (
                  <p>
                    {ar
                      ? "لا توجد مراكز تكلفة في النطاق الحالي."
                      : "No cost centres in the current scope."}
                  </p>
                ) : (
                  <ul>
                    {relationshipOptions.costCentres.map((option) => (
                      <li key={option.id}>
                        {ar ? option.labelAr : option.labelEn}
                      </li>
                    ))}
                  </ul>
                )}
              </fieldset>
              <button disabled={!state.canSave} type="submit">
                {ar ? "حفظ" : "Save"}
              </button>
              <p className="employee-form-contract-note" role="note">
                {ar
                  ? "حالة الموظف مملوكة للخادم؛ يستخدم إنشاء الموظف مسار التنسيق متعدد الخطوات."
                  : "Employee status is server-owned; employee creation uses the multi-step orchestration workflow."}
              </p>
            </form>
          )
        ) : (
          <p>
            {ar
              ? "لا يتم تحميل نموذج الموظف حتى اكتمال عقد الجلسة وتفعيل الوحدة."
              : "The employee form is not loaded until the session contract and module activation are complete."}
          </p>
        )}
      </section>
    </section>
  );
}

function message(kind: EmployeeFormState["kind"], ar: boolean) {
  const messages = {
    loading: ["جارٍ تحميل النموذج", "Loading employee form"],
    empty: ["لا توجد بيانات موظف", "No employee data"],
    "filtered-empty": [
      "لا توجد بيانات ضمن النطاق المحدد",
      "No employee data in the selected scope",
    ],
    "permission-limited": [
      "الوصول غير متاح",
      "Employee edit access is unavailable",
    ],
    validation: ["تعذر التحقق من النموذج", "Employee validation failed"],
    conflict: ["تغير الموظف على الخادم", "Employee changed on the server"],
    "stale-version": [
      "البيانات المعروضة قديمة",
      "The displayed employee data is stale",
    ],
    "rate-limited": ["طلبات كثيرة جدًا", "Too many requests"],
    "integration-error": [
      "خدمة الموارد البشرية غير متاحة",
      "HR service is unavailable",
    ],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: ["نموذج الموظف غير متاح", "Employee Form is unavailable"],
    submitting: ["جارٍ حفظ الموظف", "Saving employee"],
    "not-found": ["الصفحة غير متاحة", "Page unavailable"],
    success: ["بيانات الموظف", "Employee form"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}

function isErrorState(kind: EmployeeFormState["kind"]) {
  return [
    "validation",
    "conflict",
    "stale-version",
    "rate-limited",
    "integration-error",
    "offline",
    "not-found",
  ].includes(kind);
}

export default EmployeeFormPage;
