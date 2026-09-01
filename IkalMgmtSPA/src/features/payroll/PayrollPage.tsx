import type { SyntheticEvent } from "react";
import { formatCurrencyAmount } from "@shared/api/adapters/money";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
import type {
  Advance,
  EosCalculation,
  PayrollRun,
  PayrollView,
  SalaryProfile,
} from "./model";

type Data =
  | readonly SalaryProfile[]
  | readonly PayrollRun[]
  | PayrollRun
  | readonly Advance[]
  | readonly EosCalculation[];
export interface PayrollPageProps {
  readonly locale: "ar" | "en";
  readonly view: PayrollView;
  readonly data: Data;
  readonly employeeId: string | null;
  readonly canManage: boolean;
  readonly canApprove: boolean;
  readonly actorId: string | null;
  readonly submitting: boolean;
  readonly onCreateSalary: (v: Record<string, string>) => Promise<void>;
  readonly onCreateRun: (v: Record<string, string>) => Promise<void>;
  readonly onRunAction: (
    id: string,
    a: "calculate" | "submit" | "approve" | "post",
  ) => Promise<void>;
  readonly onCreateAdvance: (v: Record<string, string>) => Promise<void>;
  readonly onApproveAdvance: (id: string) => Promise<void>;
  readonly onCalculateEos: (
    employeeId: string,
    end: string,
    save: boolean,
  ) => Promise<void>;
}
const value = (form: FormData, name: string) => {
  const entry = form.get(name);
  return typeof entry === "string" ? entry.trim() : "";
};
const money = (value: string, currency: string, ar: boolean) =>
  formatCurrencyAmount(value, currency, ar ? "ar" : "en");

export function PayrollPage(p: PayrollPageProps) {
  const ar = p.locale === "ar";
  return (
    <section className="management-workspace">
      <header>
        <p>{ar ? "IFM-33 · رواتب" : "IFM-33 · Payroll"}</p>
        <h1>{title(p.view, ar)}</h1>
        <p>
          {ar
            ? "قيم الخادم فقط؛ الدقة أربع منازل عشرية."
            : "Backend-authoritative values with four-decimal precision."}
        </p>
      </header>
      <nav aria-label={ar ? "مسارات الرواتب" : "Payroll routes"}>
        <a href="/payroll">{ar ? "المسيرات" : "Runs"}</a>
        {" · "}
        <a href="/payroll/advances">{ar ? "السلف" : "Advances"}</a>
        {" · "}
        <a href="/payroll/eos">{ar ? "نهاية الخدمة" : "End of service"}</a>
      </nav>
      {p.view === "salary" ? (
        <Salary
          profiles={p.data as readonly SalaryProfile[]}
          employeeId={p.employeeId ?? ""}
          canManage={p.canManage}
          ar={ar}
          submit={p.onCreateSalary}
          disabled={p.submitting}
        />
      ) : null}
      {p.view === "runs" ? (
        <Runs
          runs={p.data as readonly PayrollRun[]}
          canManage={p.canManage}
          ar={ar}
          submit={p.onCreateRun}
          disabled={p.submitting}
        />
      ) : null}
      {p.view === "run-detail" ? (
        <RunDetail
          run={p.data as PayrollRun}
          actorId={p.actorId}
          canManage={p.canManage}
          canApprove={p.canApprove}
          ar={ar}
          action={p.onRunAction}
          disabled={p.submitting}
        />
      ) : null}
      {p.view === "advances" ? (
        <Advances
          advances={p.data as readonly Advance[]}
          canManage={p.canManage}
          canApprove={p.canApprove}
          actorId={p.actorId}
          ar={ar}
          create={p.onCreateAdvance}
          approve={p.onApproveAdvance}
          disabled={p.submitting}
        />
      ) : null}
      {p.view === "eos" ? (
        <Eos
          values={p.data as readonly EosCalculation[]}
          canManage={p.canManage}
          ar={ar}
          calculate={p.onCalculateEos}
          disabled={p.submitting}
        />
      ) : null}
    </section>
  );
}

function Salary({
  profiles,
  employeeId,
  canManage,
  ar,
  submit,
  disabled,
}: {
  profiles: readonly SalaryProfile[];
  employeeId: string;
  canManage: boolean;
  ar: boolean;
  submit: (v: Record<string, string>) => Promise<void>;
  disabled: boolean;
}) {
  return (
    <section>
      <h2>{ar ? "ملفات الراتب" : "Salary profiles"}</h2>
      {canManage ? (
        <form
          onSubmit={(e) => {
            form(e, submit);
          }}
        >
          <input name="employeeId" type="hidden" value={employeeId} />
          <label>
            {ar ? "الراتب الأساسي" : "Base salary"}
            <input name="baseSalary" inputMode="decimal" required />
          </label>
          <label>
            {ar ? "البدلات" : "Allowances"}
            <input
              name="allowances"
              inputMode="decimal"
              defaultValue="0.0000"
              required
            />
          </label>
          <label>
            {ar ? "الاستقطاعات" : "Deductions"}
            <input
              name="deductions"
              inputMode="decimal"
              defaultValue="0.0000"
              required
            />
          </label>
          <label>
            {ar ? "العملة" : "Currency"}
            <input
              name="currency"
              defaultValue="SAR"
              pattern="[A-Z]{3}"
              required
            />
          </label>
          <label>
            {ar ? "ساري من" : "Effective from"}
            <input name="effectiveFrom" type="date" required />
          </label>
          <label>
            {ar ? "ساري إلى" : "Effective to"}
            <input name="effectiveTo" type="date" />
          </label>
          <button disabled={disabled}>
            {ar ? "إنشاء ملف مستقبلي" : "Create future profile"}
          </button>
        </form>
      ) : null}
      <table>
        <thead>
          <tr>
            <th>{ar ? "الفترة" : "Period"}</th>
            <th>{ar ? "الأساسي" : "Base"}</th>
            <th>{ar ? "البدلات" : "Allowances"}</th>
            <th>{ar ? "الاستقطاعات" : "Deductions"}</th>
            <th>{ar ? "الحالة" : "Status"}</th>
          </tr>
        </thead>
        <tbody>
          {profiles.map((x) => (
            <tr key={x.id}>
              <td>
                {x.effectiveFrom} — {x.effectiveTo ?? "∞"}
              </td>
              <td>{money(x.baseSalary, x.currency, ar)}</td>
              <td>{money(x.allowances, x.currency, ar)}</td>
              <td>{money(x.deductions, x.currency, ar)}</td>
              <td>{operationalValueLabel(x.status, ar)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  );
}
function Runs({
  runs,
  canManage,
  ar,
  submit,
  disabled,
}: {
  runs: readonly PayrollRun[];
  canManage: boolean;
  ar: boolean;
  submit: (v: Record<string, string>) => Promise<void>;
  disabled: boolean;
}) {
  return (
    <section>
      <h2>{ar ? "مسيرات الرواتب" : "Payroll runs"}</h2>
      {canManage ? (
        <form
          onSubmit={(e) => {
            form(e, submit);
          }}
        >
          <label>
            {ar ? "معرف الكيان القانوني" : "Legal entity ID"}
            <input name="legalEntityId" required />
          </label>
          <label>
            {ar ? "من" : "Period start"}
            <input name="periodStart" type="date" required />
          </label>
          <label>
            {ar ? "إلى" : "Period end"}
            <input name="periodEnd" type="date" required />
          </label>
          <label>
            {ar ? "العملة" : "Currency"}
            <input
              name="currency"
              defaultValue="SAR"
              pattern="[A-Z]{3}"
              required
            />
          </label>
          <button disabled={disabled}>
            {ar ? "إنشاء مسير" : "Create payroll run"}
          </button>
        </form>
      ) : null}
      <table>
        <thead>
          <tr>
            <th>{ar ? "الفترة" : "Period"}</th>
            <th>{ar ? "الحالة" : "Status"}</th>
            <th>{ar ? "الإجمالي" : "Gross"}</th>
            <th>{ar ? "الصافي" : "Net"}</th>
          </tr>
        </thead>
        <tbody>
          {runs.map((x) => (
            <tr key={x.id}>
              <td>
                <a href={`/payroll/runs/${x.id}`}>
                  {x.periodStart} — {x.periodEnd}
                </a>
              </td>
              <td>{operationalValueLabel(x.status, ar)}</td>
              <td>{money(x.grossTotal, x.currency, ar)}</td>
              <td>{money(x.netTotal, x.currency, ar)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  );
}
function RunDetail({
  run,
  actorId,
  canManage,
  canApprove,
  ar,
  action,
  disabled,
}: {
  run: PayrollRun;
  actorId: string | null;
  canManage: boolean;
  canApprove: boolean;
  ar: boolean;
  action: (
    id: string,
    a: "calculate" | "submit" | "approve" | "post",
  ) => Promise<void>;
  disabled: boolean;
}) {
  const checkerAllowed =
    actorId !== null &&
    ![run.preparedBy, run.calculatedBy, run.submittedBy].includes(actorId);
  return (
    <section>
      <h2>
        {run.periodStart} — {run.periodEnd}
      </h2>
      <p>
        <b>{operationalValueLabel(run.status, ar)}</b> ·{" "}
        {money(run.grossTotal, run.currency, ar)} −{" "}
        {money(run.deductionTotal, run.currency, ar)} ={" "}
        {money(run.netTotal, run.currency, ar)}
      </p>
      <div>
        {canManage &&
        (run.status === "DRAFT" || run.status === "CALCULATED") ? (
          <button
            disabled={disabled}
            onClick={() => {
              void action(run.id, "calculate");
            }}
          >
            {ar ? "احتساب" : "Calculate"}
          </button>
        ) : null}{" "}
        {canManage && run.status === "CALCULATED" ? (
          <button
            disabled={disabled}
            onClick={() => {
              void action(run.id, "submit");
            }}
          >
            {ar ? "إرسال" : "Submit"}
          </button>
        ) : null}{" "}
        {canApprove && run.status === "SUBMITTED" ? (
          <button
            disabled={disabled || !checkerAllowed}
            title={checkerAllowed ? "" : "Checker must differ from every maker"}
            onClick={() => {
              void action(run.id, "approve");
            }}
          >
            {ar ? "اعتماد" : "Approve"}
          </button>
        ) : null}{" "}
        {canApprove && run.status === "APPROVED" ? (
          <button
            disabled={disabled || run.approvedBy !== actorId}
            onClick={() => {
              void action(run.id, "post");
            }}
          >
            {ar ? "ترحيل" : "Post"}
          </button>
        ) : null}
      </div>
      <table>
        <thead>
          <tr>
            <th>{ar ? "الموظف" : "Employee"}</th>
            <th>{ar ? "الاستحقاقات" : "Earnings"}</th>
            <th>{ar ? "استقطاع راتب" : "Salary deductions"}</th>
            <th>{ar ? "استقطاع سلفة" : "Advance deductions"}</th>
            <th>{ar ? "الصافي" : "Net"}</th>
          </tr>
        </thead>
        <tbody>
          {run.lines.map((x) => (
            <tr key={x.id}>
              <td>{x.employeeId}</td>
              <td>{money(x.earnings, run.currency, ar)}</td>
              <td>{money(x.salaryDeductions, run.currency, ar)}</td>
              <td>{money(x.advanceDeductions, run.currency, ar)}</td>
              <td>{money(x.netAmount, run.currency, ar)}</td>
            </tr>
          ))}
        </tbody>
      </table>
      {run.accountingPosting ? (
        <aside>
          <h3>{ar ? "القيد المحاسبي المصدر" : "Accounting source posting"}</h3>
          <p>
            <a
              href={`/finance/accounting?journal=${run.accountingPosting.journalEntryId}`}
            >
              {run.accountingPosting.entryNumber}
            </a>{" "}
            · {operationalValueLabel(run.accountingPosting.status, ar)} ·{" "}
            {money(run.accountingPosting.totalDebit, run.currency, ar)}
          </p>
          <p>{run.accountingPosting.correctionGuidance}</p>
          <p>{run.accountingPosting.reversalGuidance}</p>
        </aside>
      ) : (
        <p>
          {ar
            ? "لا يوجد قيد قبل الترحيل."
            : "No accounting source posting exists before Post."}
        </p>
      )}
    </section>
  );
}
function Advances({
  advances,
  canManage,
  canApprove,
  actorId,
  ar,
  create,
  approve,
  disabled,
}: {
  advances: readonly Advance[];
  canManage: boolean;
  canApprove: boolean;
  actorId: string | null;
  ar: boolean;
  create: (v: Record<string, string>) => Promise<void>;
  approve: (id: string) => Promise<void>;
  disabled: boolean;
}) {
  return (
    <section>
      <h2>{ar ? "سلف الموظفين" : "Employee advances"}</h2>
      {canManage ? (
        <form
          onSubmit={(e) => {
            form(e, create);
          }}
        >
          <input
            name="employeeId"
            placeholder={ar ? "معرف الموظف" : "Employee ID"}
            required
          />
          <input
            name="amount"
            inputMode="decimal"
            placeholder={ar ? "المبلغ" : "Amount"}
            required
          />
          <input
            name="currency"
            defaultValue="SAR"
            pattern="[A-Z]{3}"
            required
          />
          <input
            name="repaymentMonths"
            type="number"
            min="1"
            max="120"
            placeholder={ar ? "أشهر السداد" : "Repayment months"}
            required
          />
          <textarea
            name="reason"
            maxLength={1000}
            placeholder={ar ? "السبب" : "Reason"}
            required
          />
          <button disabled={disabled}>
            {ar ? "طلب سلفة" : "Request advance"}
          </button>
        </form>
      ) : null}
      <table>
        <thead>
          <tr>
            <th>{ar ? "الموظف" : "Employee"}</th>
            <th>{ar ? "المبلغ" : "Amount"}</th>
            <th>{ar ? "القسط" : "Installment"}</th>
            <th>{ar ? "المتبقي" : "Remaining"}</th>
            <th>{ar ? "الحالة" : "Status"}</th>
            <th>{ar ? "إجراء" : "Action"}</th>
          </tr>
        </thead>
        <tbody>
          {advances.map((x) => (
            <tr key={x.id}>
              <td>{x.employeeId}</td>
              <td>{money(x.amount, x.currency, ar)}</td>
              <td>{money(x.scheduledInstallment, x.currency, ar)}</td>
              <td>{money(x.remainingAmount, x.currency, ar)}</td>
              <td>{operationalValueLabel(x.status, ar)}</td>
              <td>
                {canApprove && x.status === "PENDING" ? (
                  <button
                    disabled={disabled || x.requestedBy === actorId}
                    onClick={() => {
                      void approve(x.id);
                    }}
                  >
                    {ar ? "اعتماد" : "Approve"}
                  </button>
                ) : null}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  );
}
function Eos({
  values,
  canManage,
  ar,
  calculate,
  disabled,
}: {
  values: readonly EosCalculation[];
  canManage: boolean;
  ar: boolean;
  calculate: (employeeId: string, end: string, save: boolean) => Promise<void>;
  disabled: boolean;
}) {
  const submit =
    (save: boolean) => (e: SyntheticEvent<HTMLFormElement, SubmitEvent>) => {
      e.preventDefault();
      const d = new FormData(e.currentTarget);
      void calculate(value(d, "employeeId"), value(d, "serviceEnd"), save);
    };
  return (
    <section>
      <h2>{ar ? "محاكاة نهاية الخدمة" : "End-of-service simulation"}</h2>
      <p role="note">
        {ar
          ? "المحاكاة ليست اعتماداً قانونياً للإنتاج ويجب مراجعتها وفق النظام السعودي."
          : "Simulation is not production legal advice and requires Saudi legal review."}
      </p>
      <form onSubmit={submit(false)}>
        <input
          name="employeeId"
          placeholder={ar ? "معرف الموظف" : "Employee ID"}
          required
        />
        <input name="serviceEnd" type="date" required />
        <button disabled={disabled}>{ar ? "معاينة" : "Preview"}</button>
        {canManage ? (
          <button
            disabled={disabled}
            type="button"
            onClick={(e) => {
              const f = e.currentTarget.form;
              if (f)
                void calculate(
                  value(new FormData(f), "employeeId"),
                  value(new FormData(f), "serviceEnd"),
                  true,
                );
            }}
          >
            {ar ? "حفظ الحساب" : "Save calculation"}
          </button>
        ) : null}
      </form>
      <table>
        <thead>
          <tr>
            <th>{ar ? "الموظف" : "Employee"}</th>
            <th>{ar ? "الخدمة" : "Service"}</th>
            <th>{ar ? "النتيجة" : "Result"}</th>
            <th>{ar ? "الحالة" : "Status"}</th>
          </tr>
        </thead>
        <tbody>
          {values.map((x, i) => (
            <tr key={x.id ?? `preview-${i.toString()}`}>
              <td>{x.employeeId}</td>
              <td>
                {x.serviceStart} — {x.serviceEnd} ({x.serviceDays})
              </td>
              <td>{money(x.resultAmount, x.currency, ar)}</td>
              <td>{operationalValueLabel(x.status, ar)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  );
}
function form(
  e: SyntheticEvent<HTMLFormElement, SubmitEvent>,
  submit: (v: Record<string, string>) => Promise<void>,
) {
  e.preventDefault();
  const d = new FormData(e.currentTarget);
  const v: Record<string, string> = {};
  for (const [k, x] of d.entries()) if (typeof x === "string") v[k] = x;
  void submit(v);
}
function title(view: PayrollView, ar: boolean) {
  const t = {
    runs: ["مسيرات الرواتب", "Payroll runs"],
    "run-detail": ["تفاصيل المسير", "Payroll run detail"],
    salary: ["ملف الراتب", "Salary profile"],
    advances: ["السلف", "Advances"],
    eos: ["نهاية الخدمة", "End of service"],
  } as const;
  return t[view][ar ? 0 : 1];
}
