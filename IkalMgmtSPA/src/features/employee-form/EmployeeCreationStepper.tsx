import { useState } from "react";
import type { EmployeeFormViewModel } from "./model";
import type { EmployeeRelationshipOptions } from "./relationship-options";
import type {
  EmployeeCreationCommand,
  EmployeeCreationOrchestrationResult,
} from "./orchestration";
import type { UploadLifecycleState } from "@shared/files/upload-flow";
import { operationalValueLabel } from "@shared/localization/operational-value-label";

const documentTypes = [
  "NATIONAL_ID",
  "IQAMA",
  "PASSPORT",
  "EMPLOYMENT_CONTRACT",
  "MEDICAL_CERTIFICATE",
  "QUALIFICATION",
  "OTHER",
] as const;

export function EmployeeCreationStepper({
  locale,
  employee,
  options,
  canSave,
  submitting,
  result,
  onSubmit,
  onUploadDocument,
}: {
  readonly locale: "ar" | "en";
  readonly employee: EmployeeFormViewModel;
  readonly options: EmployeeRelationshipOptions;
  readonly canSave: boolean;
  readonly submitting: boolean;
  readonly result: EmployeeCreationOrchestrationResult | null;
  readonly onSubmit?: (command: EmployeeCreationCommand) => Promise<void>;
  readonly onUploadDocument?: (
    file: File,
    onState: (state: UploadLifecycleState) => void,
  ) => Promise<string>;
}) {
  const ar = locale === "ar";
  const [step, setStep] = useState(0);
  const [command, setCommand] = useState<EmployeeCreationCommand>(() => ({
    identity: {
      employeeNumber: employee.employeeNumber,
      legalEntityId: employee.legalEntityId,
      brandId: employee.brandId,
      fullNameEn: employee.fullNameEn,
      fullNameAr: employee.fullNameAr,
      phone: employee.phone,
      email: employee.email,
      hireDate: employee.hireDate,
    },
    assignment: {
      legalEntityId: employee.legalEntityId,
      brandId: employee.brandId,
      outletId: null,
      departmentId: null,
      positionTitleEn: "",
      positionTitleAr: "",
      startDate: employee.hireDate,
      endDate: null,
    },
    account: employee.email === null ? null : { email: employee.email },
    roleIds: [],
    accessScopeIds: [],
    documents: [],
  }));
  const [uploadState, setUploadState] = useState<UploadLifecycleState | null>(
    null,
  );
  const [uploading, setUploading] = useState(false);
  const labels = ar
    ? ["الهوية", "التعيين", "الحساب", "الأدوار والنطاقات", "المستندات"]
    : ["Identity", "Assignment", "Account", "Roles and scopes", "Documents"];
  const patchIdentity = (field: string, value: string | null) => {
    setCommand((current) => ({
      ...current,
      identity: { ...current.identity, [field]: value },
    }));
  };
  const patchAssignment = (field: string, value: string | null) => {
    setCommand((current) => ({
      ...current,
      assignment: {
        ...(current.assignment ?? {
          legalEntityId: null,
          brandId: null,
          outletId: null,
          departmentId: null,
          positionTitleEn: "",
          positionTitleAr: "",
          startDate: current.identity.hireDate,
          endDate: null,
        }),
        [field]: value,
      },
    }));
  };

  return (
    <form
      className="employee-creation-stepper"
      onSubmit={(event) => {
        event.preventDefault();
        if (step < labels.length - 1) setStep((value) => value + 1);
        else void onSubmit?.(command);
      }}
    >
      <ol
        aria-label={ar ? "خطوات إنشاء الموظف" : "Employee creation steps"}
        className="employee-creation-steps"
      >
        {labels.map((label, index) => (
          <li aria-current={index === step ? "step" : undefined} key={label}>
            <button
              disabled={submitting}
              onClick={() => {
                setStep(index);
              }}
              type="button"
            >
              {index + 1}. {label}
            </button>
          </li>
        ))}
      </ol>

      {step === 0 ? (
        <fieldset>
          <legend className="employee-creation-card__semantic-title">
            {labels[0]}
          </legend>
          <h2 className="employee-creation-card__title">{labels[0]}</h2>
          <Text
            label={ar ? "الرقم الوظيفي" : "Employee number"}
            required
            value={command.identity.employeeNumber}
            onChange={(value) => {
              patchIdentity("employeeNumber", value);
            }}
          />
          <Text
            label="English name"
            required
            value={command.identity.fullNameEn}
            onChange={(value) => {
              patchIdentity("fullNameEn", value);
            }}
          />
          <Text
            label="الاسم بالعربية"
            direction="rtl"
            required
            value={command.identity.fullNameAr}
            onChange={(value) => {
              patchIdentity("fullNameAr", value);
            }}
          />
          <Text
            label={ar ? "الهاتف" : "Phone"}
            direction="ltr"
            required
            value={command.identity.phone}
            onChange={(value) => {
              patchIdentity("phone", value);
            }}
          />
          <Text
            label={ar ? "البريد الإلكتروني للموظف" : "Employee email"}
            direction="ltr"
            type="email"
            value={command.identity.email ?? ""}
            onChange={(value) => {
              patchIdentity("email", value || null);
            }}
          />
          <Text
            label={ar ? "تاريخ التعيين" : "Hire date"}
            required
            type="date"
            value={command.identity.hireDate}
            onChange={(value) => {
              patchIdentity("hireDate", value);
            }}
          />
          <Select
            label={ar ? "الكيان القانوني" : "Legal entity"}
            locale={locale}
            options={options.legalEntities}
            value={command.identity.legalEntityId}
            onChange={(value) => {
              patchIdentity("legalEntityId", value);
            }}
          />
          <Select
            label={ar ? "العلامة التجارية" : "Brand"}
            locale={locale}
            options={options.brands}
            value={command.identity.brandId}
            onChange={(value) => {
              patchIdentity("brandId", value);
            }}
          />
        </fieldset>
      ) : null}

      {step === 1 && command.assignment !== null ? (
        <fieldset>
          <legend className="employee-creation-card__semantic-title">
            {labels[1]}
          </legend>
          <h2 className="employee-creation-card__title">{labels[1]}</h2>
          <Text
            label="English position title"
            required
            value={command.assignment.positionTitleEn}
            onChange={(value) => {
              patchAssignment("positionTitleEn", value);
            }}
          />
          <Text
            label="المسمى الوظيفي بالعربية"
            direction="rtl"
            required
            value={command.assignment.positionTitleAr}
            onChange={(value) => {
              patchAssignment("positionTitleAr", value);
            }}
          />
          <Select
            label={ar ? "الكيان القانوني للتعيين" : "Assignment legal entity"}
            locale={locale}
            options={options.legalEntities}
            value={command.assignment.legalEntityId}
            onChange={(value) => {
              patchAssignment("legalEntityId", value);
            }}
          />
          <Select
            label={ar ? "العلامة التجارية للتعيين" : "Assignment brand"}
            locale={locale}
            options={options.brands}
            value={command.assignment.brandId}
            onChange={(value) => {
              patchAssignment("brandId", value);
            }}
          />
          <Select
            label={ar ? "الفرع" : "Outlet"}
            locale={locale}
            options={options.outlets}
            value={command.assignment.outletId}
            onChange={(value) => {
              patchAssignment("outletId", value);
            }}
          />
          <Select
            label={ar ? "القسم" : "Department"}
            locale={locale}
            options={options.departments}
            value={command.assignment.departmentId}
            onChange={(value) => {
              patchAssignment("departmentId", value);
            }}
          />
          <Text
            label={ar ? "بداية التعيين" : "Assignment start"}
            required
            type="date"
            value={command.assignment.startDate}
            onChange={(value) => {
              patchAssignment("startDate", value);
            }}
          />
          <Text
            label={ar ? "نهاية التعيين" : "Assignment end"}
            type="date"
            value={command.assignment.endDate ?? ""}
            onChange={(value) => {
              patchAssignment("endDate", value || null);
            }}
          />
        </fieldset>
      ) : null}

      {step === 2 ? (
        <fieldset>
          <legend className="employee-creation-card__semantic-title">
            {labels[2]}
          </legend>
          <h2 className="employee-creation-card__title">{labels[2]}</h2>
          <label>
            <input
              checked={command.account !== null}
              onChange={(event) => {
                setCommand((current) => ({
                  ...current,
                  account: event.target.checked
                    ? { email: current.identity.email ?? "" }
                    : null,
                }));
              }}
              type="checkbox"
            />
            {ar ? "إنشاء حساب موظف" : "Create employee account"}
          </label>
          {command.account === null ? null : (
            <Text
              label={ar ? "بريد تسجيل الدخول" : "Account email"}
              direction="ltr"
              required
              type="email"
              value={command.account.email}
              onChange={(value) => {
                setCommand((current) => ({
                  ...current,
                  account: { email: value },
                }));
              }}
            />
          )}
          <p role="note">
            {ar
              ? "ينشئ الخادم كلمة مرور مؤقتة ولا يعيدها إلى المتصفح."
              : "The server generates the temporary password and never returns it to the browser."}
          </p>
        </fieldset>
      ) : null}

      {step === 3 ? (
        <fieldset>
          <legend className="employee-creation-card__semantic-title">
            {labels[3]}
          </legend>
          <h2 className="employee-creation-card__title">{labels[3]}</h2>
          <Checks
            label={ar ? "الأدوار" : "Roles"}
            locale={locale}
            options={options.roles ?? []}
            selected={command.roleIds}
            onChange={(roleIds) => {
              setCommand((current) => ({ ...current, roleIds }));
            }}
          />
          <Checks
            label={ar ? "نطاقات الوصول" : "Access scopes"}
            locale={locale}
            options={options.accessScopes ?? []}
            selected={command.accessScopeIds}
            onChange={(accessScopeIds) => {
              setCommand((current) => ({ ...current, accessScopeIds }));
            }}
          />
        </fieldset>
      ) : null}

      {step === 4 ? (
        <fieldset>
          <legend className="employee-creation-card__semantic-title">
            {labels[4]}
          </legend>
          <h2 className="employee-creation-card__title">{labels[4]}</h2>
          <label>
            {ar ? "نوع المستند" : "Document type"}
            <select
              defaultValue="EMPLOYMENT_CONTRACT"
              id="employee-document-type"
            >
              {documentTypes.map((type) => (
                <option key={type} value={type}>
                  {ar
                    ? operationalValueLabel(type, ar)
                    : type.replaceAll("_", " ")}
                </option>
              ))}
            </select>
          </label>
          <label>
            {ar ? "ملف خاص" : "Private document file"}
            <input id="employee-document-file" type="file" />
          </label>
          <label>
            {ar ? "تاريخ الانتهاء" : "Expiry date"}
            <input id="employee-document-expiry" type="date" />
          </label>
          <button
            disabled={uploading || onUploadDocument === undefined}
            onClick={() => {
              const fileInput = document.getElementById(
                "employee-document-file",
              ) as HTMLInputElement | null;
              const typeInput = document.getElementById(
                "employee-document-type",
              ) as HTMLSelectElement | null;
              const expiryInput = document.getElementById(
                "employee-document-expiry",
              ) as HTMLInputElement | null;
              const file = fileInput?.files?.[0];
              if (
                file === undefined ||
                typeInput === null ||
                onUploadDocument === undefined
              )
                return;
              setUploading(true);
              void onUploadDocument(file, setUploadState)
                .then((fileId) => {
                  setCommand((current) => ({
                    ...current,
                    documents: [
                      ...current.documents,
                      {
                        type: typeInput.value,
                        fileId,
                        expiresAt:
                          expiryInput?.value === ""
                            ? null
                            : (expiryInput?.value ?? null),
                        filename: file.name,
                      },
                    ],
                  }));
                })
                .finally(() => {
                  setUploading(false);
                });
            }}
            type="button"
          >
            {ar ? "رفع وفحص المستند" : "Upload and scan document"}
          </button>
          {uploadState === null ? null : (
            <p aria-live="polite">
              {ar ? "حالة الرفع" : "Upload state"}: {uploadState.phase}
            </p>
          )}
          <ul>
            {command.documents.map((item) => (
              <li key={item.fileId}>
                <bdi>{item.filename ?? item.fileId}</bdi> —{" "}
                {operationalValueLabel(item.type, ar)}
              </li>
            ))}
          </ul>
          <CreationResult locale={locale} result={result} />
        </fieldset>
      ) : null}

      <div>
        <button
          disabled={step === 0 || submitting}
          onClick={() => {
            setStep((value) => value - 1);
          }}
          type="button"
        >
          {ar ? "السابق" : "Back"}
        </button>
        <button disabled={!canSave || submitting || uploading} type="submit">
          {step === labels.length - 1
            ? result?.recoverable === true
              ? ar
                ? "استئناف الإنشاء"
                : "Resume creation"
              : ar
                ? "إنشاء الموظف"
                : "Create employee"
            : ar
              ? "التالي"
              : "Next"}
        </button>
      </div>
    </form>
  );
}

function CreationResult({
  locale,
  result,
}: {
  readonly locale: "ar" | "en";
  readonly result: EmployeeCreationOrchestrationResult | null;
}) {
  if (result === null) return null;
  const ar = locale === "ar";
  return (
    <section
      aria-live="polite"
      className={`employee-orchestration ${result.status.toLowerCase()}`}
    >
      <h3>
        {ar ? "حالة إنشاء الموظف" : "Employee creation state"}:{" "}
        {operationalValueLabel(result.status, ar)}
      </h3>
      {result.employeeId === null ? null : (
        <p>
          {ar ? "معرف الموظف" : "Employee ID"}: <bdi>{result.employeeId}</bdi>
        </p>
      )}
      <ol>
        {result.steps.map((item) => (
          <li key={item.id}>
            <strong>{item.id}</strong>: {operationalValueLabel(item.status, ar)}
            {item.errorCode === null ? null : (
              <>
                {" "}
                — <bdi>{item.errorCode}</bdi>
              </>
            )}
          </li>
        ))}
      </ol>
      {result.recoverable ? (
        <p role="alert">
          {ar
            ? "يمكن استئناف الخطوات غير المكتملة بأمان."
            : "Incomplete steps can be resumed safely."}
        </p>
      ) : null}
    </section>
  );
}

function Text({
  label,
  value,
  onChange,
  required = false,
  type = "text",
  direction,
}: {
  readonly label: string;
  readonly value: string;
  readonly onChange: (value: string) => void;
  readonly required?: boolean;
  readonly type?: string;
  readonly direction?: "ltr" | "rtl";
}) {
  return (
    <label>
      {label}
      <input
        dir={direction}
        onChange={(event) => {
          onChange(event.target.value);
        }}
        required={required}
        type={type}
        value={value}
      />
    </label>
  );
}

function Select({
  label,
  value,
  options,
  locale,
  onChange,
}: {
  readonly label: string;
  readonly value: string | null;
  readonly options: EmployeeRelationshipOptions["brands"];
  readonly locale: "ar" | "en";
  readonly onChange: (value: string | null) => void;
}) {
  return (
    <label>
      {label}
      <select
        onChange={(event) => {
          onChange(event.target.value || null);
        }}
        value={value ?? ""}
      >
        <option value="">—</option>
        {options.map((option) => (
          <option disabled={!option.active} key={option.id} value={option.id}>
            {locale === "ar" ? option.labelAr : option.labelEn}
          </option>
        ))}
      </select>
    </label>
  );
}

function Checks({
  label,
  options,
  selected,
  locale,
  onChange,
}: {
  readonly label: string;
  readonly options: EmployeeRelationshipOptions["brands"];
  readonly selected: readonly string[];
  readonly locale: "ar" | "en";
  readonly onChange: (ids: readonly string[]) => void;
}) {
  return (
    <fieldset>
      <legend className="employee-creation-card__semantic-title">
        {label}
      </legend>
      <h3 className="employee-creation-card__title employee-creation-card__title--nested">
        {label}
      </h3>
      {options.length === 0 ? (
        <p>
          {locale === "ar" ? "لا توجد خيارات متاحة." : "No available options."}
        </p>
      ) : (
        options.map((option) => (
          <label key={option.id}>
            <input
              checked={selected.includes(option.id)}
              disabled={!option.active}
              onChange={(event) => {
                onChange(
                  event.target.checked
                    ? [...selected, option.id]
                    : selected.filter((id) => id !== option.id),
                );
              }}
              type="checkbox"
            />
            {locale === "ar" ? option.labelAr : option.labelEn}
          </label>
        ))
      )}
    </fieldset>
  );
}
