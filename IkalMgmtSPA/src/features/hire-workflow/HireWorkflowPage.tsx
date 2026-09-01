import type { SyntheticEvent } from "react";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { SpaLink } from "@shared/ui/SpaLink";
import { UnderDevelopmentCard } from "@shared/ui/UnderDevelopmentCard";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
import type {
  EmployeeCreationCommand,
  HireCase,
  HireWorkflowState,
  OnboardingAction,
} from "./model";

interface Access {
  readonly mayEnter: boolean;
  readonly mayAcceptApplication: boolean;
  readonly mayProvisionAccount: boolean;
  readonly mayAssignScope: boolean;
  readonly mayRegisterDocuments: boolean;
}

export function HireWorkflowPage({
  locale,
  state,
  access,
  underDevelopment = false,
  onCreateCase,
  onRunAction,
  onEmployeeOrchestration,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state: HireWorkflowState;
  readonly access: Access;
  readonly underDevelopment?: boolean;
  readonly onCreateCase?:
    | ((input: {
        readonly applicationId: string | null;
        readonly employeeId: string | null;
        readonly nameEn: string;
        readonly nameAr: string;
        readonly notes: string;
      }) => Promise<void>)
    | undefined;
  readonly onRunAction?:
    ((item: HireCase, action: OnboardingAction) => Promise<void>) | undefined;
  readonly onEmployeeOrchestration?:
    | ((item: HireCase, command: EmployeeCreationCommand) => Promise<void>)
    | undefined;
}) {
  const ar = locale === "ar";
  return (
    <section className="hire-workflow-page" aria-labelledby="hire-title">
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "الموارد البشرية", "التهيئة"]
            : ["Home", "HR", "Onboarding"]
        }
        title={ar ? "تهيئة الموظفين" : "Onboarding"}
      />
      <h1 id="hire-title">{ar ? "تهيئة الموظفين" : "Onboarding"}</h1>
      <nav aria-label={ar ? "مسارات التهيئة" : "Onboarding routes"}>
        <SpaLink href="/hr/onboarding">
          {ar ? "قائمة الحالات" : "Queue"}
        </SpaLink>
        {" · "}
        <SpaLink href="/hr/onboarding/new">
          {ar ? "حالة جديدة" : "Create case"}
        </SpaLink>
      </nav>
      {underDevelopment ? (
        <UnderDevelopmentCard
          locale={locale}
          testId="hire-workflow-development-card"
        />
      ) : (
        <section
          className="hire-workflow-state"
          aria-busy={state.kind === "loading" || state.kind === "submitting"}
          role={
            state.kind === "not-found" || state.kind === "integration-error"
              ? "alert"
              : "status"
          }
        >
          {state.kind === "loading" ? (
            <h2>{ar ? "جارٍ التحميل" : "Loading onboarding"}</h2>
          ) : null}
          {state.kind === "submitting" ? (
            <h2>{ar ? "جارٍ التنفيذ" : "Running server action"}</h2>
          ) : null}
          {state.kind === "permission-limited" ? (
            <h2>{ar ? "الوصول غير متاح" : "Access unavailable"}</h2>
          ) : null}
          {state.kind === "not-found" ? (
            <h2>{ar ? "الصفحة غير متاحة" : "Page unavailable"}</h2>
          ) : null}
          {[
            "validation",
            "conflict",
            "rate-limited",
            "integration-error",
            "offline",
          ].includes(state.kind) ? (
            <h2>{hireFailureMessage(state.kind, ar)}</h2>
          ) : null}
          {state.kind === "queue" ? (
            <Queue cases={state.cases} ar={ar} />
          ) : null}
          {state.kind === "create" ? (
            <CreateCaseForm ar={ar} onSubmit={onCreateCase} />
          ) : null}
          {state.kind === "detail" ? (
            <CaseDetail
              access={access}
              ar={ar}
              item={state.item}
              orchestration={state.orchestration}
              onEmployeeOrchestration={onEmployeeOrchestration}
              onRunAction={onRunAction}
            />
          ) : null}
        </section>
      )}
    </section>
  );
}

function hireFailureMessage(
  kind: HireWorkflowState["kind"],
  ar: boolean,
): string {
  const messages = {
    validation: ["بيانات التهيئة غير صالحة", "Onboarding data is invalid"],
    conflict: ["تعارضت بيانات التهيئة", "Onboarding data is in conflict"],
    "rate-limited": ["طلبات كثيرة جدًا", "Too many requests"],
    "integration-error": ["الخدمة غير متاحة", "Onboarding service unavailable"],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
  } as const;
  const message = messages[kind as keyof typeof messages];
  return message[ar ? 0 : 1];
}

function Queue({
  cases,
  ar,
}: {
  readonly cases: readonly HireCase[];
  readonly ar: boolean;
}) {
  return (
    <section aria-labelledby="onboarding-queue-title">
      <h2 id="onboarding-queue-title">
        {ar ? "قائمة التهيئة" : "Onboarding queue"}
      </h2>
      {cases.length === 0 ? (
        <p>{ar ? "لا توجد حالات" : "No onboarding cases"}</p>
      ) : (
        <ul>
          {cases.map((item) => (
            <li key={item.id}>
              <SpaLink href={`/hr/onboarding/${item.id}`}>
                {ar ? item.nameAr : item.nameEn}
              </SpaLink>
              {" — "}
              <bdi>{operationalValueLabel(item.status, ar)}</bdi>
              {" — "}
              <span>
                {
                  item.checklist.filter((step) => step.status === "COMPLETED")
                    .length
                }
                /{item.checklist.length}
              </span>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}

function CreateCaseForm({
  ar,
  onSubmit,
}: {
  readonly ar: boolean;
  readonly onSubmit?:
    | ((input: {
        applicationId: string | null;
        employeeId: string | null;
        nameEn: string;
        nameAr: string;
        notes: string;
      }) => Promise<void>)
    | undefined;
}) {
  return (
    <form
      onSubmit={(event) => {
        event.preventDefault();
        if (onSubmit === undefined) return;
        const data = new FormData(event.currentTarget);
        void onSubmit({
          applicationId: optional(data, "applicationId"),
          employeeId: optional(data, "employeeId"),
          nameEn: required(data, "nameEn"),
          nameAr: required(data, "nameAr"),
          notes: optional(data, "notes") ?? "",
        });
      }}
    >
      <h2>{ar ? "إنشاء حالة تهيئة" : "Create onboarding case"}</h2>
      <Field
        name="applicationId"
        label={ar ? "معرّف طلب التوظيف (اختياري)" : "Application ID (optional)"}
      />
      <Field
        name="employeeId"
        label={
          ar ? "معرّف موظف موجود (اختياري)" : "Existing employee ID (optional)"
        }
      />
      <Field
        name="nameEn"
        label={ar ? "الاسم بالإنجليزية" : "English name"}
        required
      />
      <Field
        name="nameAr"
        label={ar ? "الاسم بالعربية" : "Arabic name"}
        required
      />
      <Field name="notes" label={ar ? "ملاحظات" : "Notes"} />
      <button type="submit">{ar ? "إنشاء" : "Create case"}</button>
    </form>
  );
}

function CaseDetail({
  item,
  access,
  ar,
  orchestration,
  onRunAction,
  onEmployeeOrchestration,
}: {
  readonly item: HireCase;
  readonly access: Access;
  readonly ar: boolean;
  readonly orchestration: Extract<
    HireWorkflowState,
    { kind: "detail" }
  >["orchestration"];
  readonly onRunAction?:
    ((item: HireCase, action: OnboardingAction) => Promise<void>) | undefined;
  readonly onEmployeeOrchestration?:
    | ((item: HireCase, command: EmployeeCreationCommand) => Promise<void>)
    | undefined;
}) {
  return (
    <article>
      <h2>{ar ? item.nameAr : item.nameEn}</h2>
      <p>
        <bdi>{operationalValueLabel(item.status, ar)}</bdi> ·{" "}
        <bdi>{item.id}</bdi>
      </p>
      <h3>{ar ? "قائمة التحقق والملكية" : "Checklist and ownership"}</h3>
      <ul>
        {item.checklist.map((step) => (
          <li key={step.key}>
            <bdi>{step.key}</bdi>
            {" — "}
            <bdi>{operationalValueLabel(step.status, ar)}</bdi>
            {" — "}
            {ar ? "المالك" : "Owner"}: <bdi>{step.owner}</bdi>
          </li>
        ))}
      </ul>
      <div className="hire-workflow-actions">
        {item.allowedActions
          .filter((action) => action !== "CREATE_EMPLOYEE")
          .map((action) => {
            const permitted =
              action !== "ACCEPT_APPLICATION" || access.mayAcceptApplication;
            return (
              <button
                key={action}
                type="button"
                disabled={!permitted || onRunAction === undefined}
                onClick={() => {
                  if (permitted && onRunAction !== undefined)
                    void onRunAction(item, action);
                }}
              >
                {label(action, ar)}
              </button>
            );
          })}
      </div>
      {item.allowedActions.includes("CREATE_EMPLOYEE") ? (
        <EmployeeOrchestrationForm
          ar={ar}
          item={item}
          access={access}
          onSubmit={onEmployeeOrchestration}
        />
      ) : null}
      {orchestration === null ? null : (
        <section aria-labelledby="orchestration-result-title">
          <h3 id="orchestration-result-title">
            {ar ? "نتيجة إنشاء الموظف" : "Employee creation result"}
          </h3>
          <p>
            <bdi>{operationalValueLabel(orchestration.status, ar)}</bdi>
            {orchestration.recoverable
              ? ` — ${ar ? "قابل لإعادة المحاولة" : "Retry available"}`
              : ""}
          </p>
          <ul>
            {orchestration.steps.map((step) => (
              <li key={step.id}>
                <bdi>{step.id}</bdi> —{" "}
                <bdi>{operationalValueLabel(step.status, ar)}</bdi>
                {step.errorCode ? ` — ${step.errorCode}` : ""}
              </li>
            ))}
          </ul>
        </section>
      )}
    </article>
  );
}

function EmployeeOrchestrationForm({
  ar,
  item,
  access,
  onSubmit,
}: {
  readonly ar: boolean;
  readonly item: HireCase;
  readonly access: Access;
  readonly onSubmit?:
    | ((item: HireCase, command: EmployeeCreationCommand) => Promise<void>)
    | undefined;
}) {
  return (
    <form
      onSubmit={(event) => {
        submitEmployee(event, item, access, onSubmit);
      }}
    >
      <h3>
        {ar
          ? "إنشاء الموظف والحساب والوصول"
          : "Create employee, account, and access"}
      </h3>
      <Field
        name="legalEntityId"
        label={ar ? "معرّف الكيان القانوني" : "Legal entity ID"}
        required
      />
      <Field name="brandId" label={ar ? "معرّف العلامة" : "Brand ID"} />
      <Field
        name="employeeNumber"
        label={ar ? "الرقم الوظيفي" : "Employee number"}
        required
      />
      <Field
        name="fullNameEn"
        label={ar ? "الاسم بالإنجليزية" : "English name"}
        required
        defaultValue={item.nameEn}
      />
      <Field
        name="fullNameAr"
        label={ar ? "الاسم بالعربية" : "Arabic name"}
        required
        defaultValue={item.nameAr}
      />
      <Field name="phone" label={ar ? "الهاتف" : "Phone"} required />
      <Field name="email" label={ar ? "البريد الإلكتروني" : "Email"} />
      <Field
        name="hireDate"
        label={ar ? "تاريخ التعيين" : "Hire date"}
        required
        type="date"
      />
      <Field
        name="positionTitleEn"
        label={ar ? "المسمى الإنجليزي" : "English position title"}
      />
      <Field
        name="positionTitleAr"
        label={ar ? "المسمى العربي" : "Arabic position title"}
      />
      {access.mayProvisionAccount ? (
        <Field
          name="accountEmail"
          label={ar ? "بريد الحساب" : "Account email"}
        />
      ) : null}
      {access.mayAssignScope ? (
        <>
          <Field
            name="roleIds"
            label={ar ? "معرّفات الأدوار" : "Role IDs (comma-separated)"}
          />
          <Field
            name="scopeIds"
            label={ar ? "معرّفات النطاقات" : "Scope IDs (comma-separated)"}
          />
        </>
      ) : null}
      {access.mayRegisterDocuments ? (
        <>
          <Field
            name="documentFileId"
            label={ar ? "معرّف ملف الوثيقة" : "Document file ID"}
          />
          <Field
            name="documentType"
            label={ar ? "نوع الوثيقة" : "Document type"}
          />
        </>
      ) : null}
      <button type="submit">
        {ar ? "تنفيذ الإجراء المسموح" : "Run allowed creation"}
      </button>
    </form>
  );
}

function submitEmployee(
  event: SyntheticEvent<HTMLFormElement>,
  item: HireCase,
  access: Access,
  onSubmit:
    | ((item: HireCase, command: EmployeeCreationCommand) => Promise<void>)
    | undefined,
) {
  event.preventDefault();
  if (onSubmit === undefined) return;
  const data = new FormData(event.currentTarget);
  const positionTitleEn = optional(data, "positionTitleEn");
  const positionTitleAr = optional(data, "positionTitleAr");
  const fileId = optional(data, "documentFileId");
  void onSubmit(item, {
    identity: {
      legalEntityId: optional(data, "legalEntityId"),
      brandId: optional(data, "brandId"),
      employeeNumber: required(data, "employeeNumber"),
      fullNameEn: required(data, "fullNameEn"),
      fullNameAr: required(data, "fullNameAr"),
      phone: required(data, "phone"),
      email: optional(data, "email"),
      hireDate: required(data, "hireDate"),
    },
    assignment:
      positionTitleEn && positionTitleAr
        ? {
            legalEntityId: optional(data, "legalEntityId"),
            brandId: optional(data, "brandId"),
            outletId: null,
            departmentId: null,
            positionTitleEn,
            positionTitleAr,
            startDate: required(data, "hireDate"),
            endDate: null,
          }
        : null,
    account:
      access.mayProvisionAccount && optional(data, "accountEmail")
        ? { email: required(data, "accountEmail") }
        : null,
    roleIds: access.mayAssignScope ? csv(data, "roleIds") : [],
    accessScopeIds: access.mayAssignScope ? csv(data, "scopeIds") : [],
    documents:
      access.mayRegisterDocuments && fileId
        ? [
            {
              type: optional(data, "documentType") ?? "EMPLOYMENT_CONTRACT",
              fileId,
              expiresAt: null,
            },
          ]
        : [],
  });
}

function Field({
  name,
  label,
  required: mandatory = false,
  defaultValue,
  type = "text",
}: {
  readonly name: string;
  readonly label: string;
  readonly required?: boolean;
  readonly defaultValue?: string;
  readonly type?: string;
}) {
  return (
    <label>
      {label}
      <input
        defaultValue={defaultValue}
        name={name}
        required={mandatory}
        type={type}
      />
    </label>
  );
}
function required(data: FormData, name: string): string {
  return optional(data, name) ?? "";
}
function optional(data: FormData, name: string): string | null {
  const value = data.get(name);
  return typeof value === "string" && value.trim() !== "" ? value.trim() : null;
}
function csv(data: FormData, name: string): readonly string[] {
  return (optional(data, name) ?? "")
    .split(",")
    .map((value) => value.trim())
    .filter(Boolean);
}
function label(action: OnboardingAction, ar: boolean): string {
  const labels: Record<OnboardingAction, readonly [string, string]> = {
    ACCEPT_APPLICATION: ["قبول المتقدم", "Accept applicant"],
    START: ["بدء التهيئة", "Start onboarding"],
    CREATE_EMPLOYEE: ["إنشاء الموظف", "Create employee"],
    VERIFY_DOCUMENTS: ["اعتماد الوثائق", "Verify documents"],
    PROVISION_ACCESS: ["تجهيز الوصول", "Provision access"],
    ACTIVATE: ["تفعيل", "Activate"],
    CANCEL: ["إلغاء", "Cancel"],
  };
  return labels[action][ar ? 0 : 1];
}

export default HireWorkflowPage;
