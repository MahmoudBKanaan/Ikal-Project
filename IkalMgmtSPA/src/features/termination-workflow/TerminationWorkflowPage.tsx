import { Link } from "react-router-dom";
import { PageMeta } from "@shared/ui/PageMeta";
import { formatCurrencyAmount } from "@shared/api/adapters/money";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
import type {
  AccessTiming,
  EmployeeOption,
  TerminationCase,
  TerminationChecklistInput,
} from "./api";

interface Props {
  readonly view: "queue" | "create" | "detail";
  readonly locale: "ar" | "en";
  readonly cases: readonly TerminationCase[];
  readonly employees: readonly EmployeeOption[];
  readonly loading: boolean;
  readonly submitting: boolean;
  readonly error: string | null;
  readonly onApprove: (id: string) => Promise<void>;
  readonly onExecute: (id: string) => Promise<void>;
  readonly onSubmitCreate: (
    employeeId: string,
    reasonEn: string,
    reasonAr: string,
    effectiveAt: string,
    accessTiming: AccessTiming,
    checklist: TerminationChecklistInput,
  ) => Promise<void>;
}

export function TerminationWorkflowPage(props: Props) {
  const ar = props.locale === "ar";
  const item = props.cases[0];
  return (
    <section aria-busy={props.loading || props.submitting}>
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "الموارد البشرية", "إنهاء الخدمة"]
            : ["Home", "HR", "Terminations"]
        }
        title={ar ? "إنهاء الخدمة" : "Terminations"}
      />
      <h1>
        {props.view === "create"
          ? ar
            ? "إنشاء إنهاء خدمة"
            : "Create termination"
          : props.view === "detail"
            ? ar
              ? "تفاصيل إنهاء الخدمة"
              : "Termination detail"
            : ar
              ? "طلبات إنهاء الخدمة"
              : "Termination queue"}
      </h1>
      {props.error ? <p role="alert">{props.error}</p> : null}
      {props.loading ? (
        <p role="status">{ar ? "جارٍ التحميل" : "Loading"}</p>
      ) : null}
      {props.view === "queue" ? (
        <section aria-labelledby="termination-queue">
          <div className="page-actions">
            <Link to="/hr/terminations/new">
              {ar ? "إنشاء طلب" : "Create case"}
            </Link>
          </div>
          <h2 id="termination-queue">{ar ? "قائمة الانتظار" : "Queue"}</h2>
          {props.cases.length === 0 ? (
            <p>{ar ? "لا توجد طلبات" : "No termination cases"}</p>
          ) : (
            <ul>
              {props.cases.map((value) => (
                <li key={value.id}>
                  <Link to={`/hr/terminations/${value.id}`}>
                    {ar ? value.reasonAr : value.reasonEn}
                  </Link>{" "}
                  — {operationalValueLabel(value.status, ar)} —{" "}
                  <bdi>{value.employeeId}</bdi>
                </li>
              ))}
            </ul>
          )}
        </section>
      ) : null}
      {props.view === "create" ? <CreateForm {...props} /> : null}
      {props.view === "detail" && item ? (
        <TerminationDetail
          item={item}
          ar={ar}
          submitting={props.submitting}
          onApprove={props.onApprove}
          onExecute={props.onExecute}
        />
      ) : null}
    </section>
  );
}

function CreateForm(props: Props) {
  const ar = props.locale === "ar";
  return (
    <form
      onSubmit={(event) => {
        event.preventDefault();
        const data = new FormData(event.currentTarget);
        const timing = toText(data.get("accessTiming")) as AccessTiming;
        const effective = toText(data.get("effectiveAt"));
        void props.onSubmitCreate(
          toText(data.get("employeeId")),
          toText(data.get("reasonEn")).trim(),
          toText(data.get("reasonAr")).trim(),
          new Date(effective).toISOString(),
          timing,
          {
            assignmentsClosed: data.has("assignmentsClosed"),
            documentsReviewed: data.has("documentsReviewed"),
            assetsReturned: data.has("assetsReturned"),
            openRequestsResolved: data.has("openRequestsResolved"),
          },
        );
      }}
    >
      <label>
        {ar ? "الموظف" : "Employee"}
        <select name="employeeId" required>
          <option value="">{ar ? "اختر" : "Select"}</option>
          {props.employees.map((employee) => (
            <option key={employee.id} value={employee.id}>
              {employee.label}
            </option>
          ))}
        </select>
      </label>
      <label>
        {ar ? "السبب بالإنجليزية" : "Reason (English)"}
        <textarea name="reasonEn" maxLength={1000} required />
      </label>
      <label>
        {ar ? "السبب بالعربية" : "Reason (Arabic)"}
        <textarea name="reasonAr" maxLength={1000} required />
      </label>
      <label>
        {ar ? "وقت السريان" : "Effective date and time"}
        <input name="effectiveAt" type="datetime-local" required />
      </label>
      <label>
        {ar ? "توقيت إيقاف الوصول" : "Access timing"}
        <select name="accessTiming" required>
          <option value="AT_EFFECTIVE_DATE">
            {ar ? "عند وقت السريان" : "At effective time"}
          </option>
          <option value="IMMEDIATE">
            {ar ? "فور الاعتماد" : "Immediately on approval"}
          </option>
        </select>
      </label>
      <fieldset>
        <legend>{ar ? "قائمة التحقق" : "Checklist"}</legend>
        {(
          [
            "assignmentsClosed",
            "documentsReviewed",
            "assetsReturned",
            "openRequestsResolved",
          ] as const
        ).map((key) => (
          <label key={key}>
            <input name={key} type="checkbox" required />
            {labels[key][ar ? 0 : 1]}
          </label>
        ))}
      </fieldset>
      <p>
        {ar
          ? "يحسب الخادم مستحقات نهاية الخدمة من ملف الراتب الفعال."
          : "The server calculates the final amount from the effective salary profile."}
      </p>
      <button disabled={props.submitting} type="submit">
        {ar ? "إنشاء" : "Create"}
      </button>
    </form>
  );
}

const labels = {
  assignmentsClosed: ["إغلاق التكليفات", "Assignments closed"],
  documentsReviewed: ["مراجعة المستندات", "Documents reviewed"],
  assetsReturned: ["إرجاع العهد", "Assets returned"],
  openRequestsResolved: ["حل الطلبات المفتوحة", "Open requests resolved"],
} as const;

function TerminationDetail({
  item,
  ar,
  submitting,
  onApprove,
  onExecute,
}: {
  item: TerminationCase;
  ar: boolean;
  submitting: boolean;
  onApprove: (id: string) => Promise<void>;
  onExecute: (id: string) => Promise<void>;
}) {
  const format = (value: string | null) =>
    value
      ? new Intl.DateTimeFormat(ar ? "ar-SA" : "en-SA", {
          dateStyle: "medium",
          timeStyle: "short",
          timeZone: "Asia/Riyadh",
        }).format(new Date(value))
      : "—";
  return (
    <article>
      <p>
        <bdi>{item.employeeId}</bdi>
      </p>
      <p>{ar ? item.reasonAr : item.reasonEn}</p>
      <dl>
        <dt>{ar ? "الحالة" : "Status"}</dt>
        <dd>{operationalValueLabel(item.status, ar)}</dd>
        <dt>{ar ? "السريان" : "Effective"}</dt>
        <dd>{format(item.effectiveAt)}</dd>
        <dt>{ar ? "توقيت الوصول" : "Access timing"}</dt>
        <dd>{item.accessTiming}</dd>
        <dt>{ar ? "الحساب النهائي" : "Final calculation"}</dt>
        <dd>
          <bdi>
            {formatCurrencyAmount(
              item.finalCalculationAmount,
              item.finalCalculationCurrency,
              ar ? "ar" : "en",
            )}
          </bdi>
        </dd>
        <dt>{ar ? "حالة إلغاء الجلسات" : "Session revocation"}</dt>
        <dd>
          {item.revocationStatus} ({item.revokedSessions})
        </dd>
        <dt>{ar ? "وقت الإلغاء" : "Revoked at"}</dt>
        <dd>{format(item.revokedAt)}</dd>
      </dl>
      <h2>{ar ? "الموافقات" : "Approvals"}</h2>
      <p>
        {ar ? "الطالب" : "Requested by"}: <bdi>{item.requestedBy ?? "—"}</bdi>
      </p>
      <p>
        {ar ? "المعتمد" : "Approved by"}: <bdi>{item.approvedBy ?? "—"}</bdi>{" "}
        {format(item.approvedAt)}
      </p>
      {item.status === "DRAFT" ? (
        <button
          disabled={submitting}
          onClick={() => void onApprove(item.id)}
          type="button"
        >
          {ar ? "اعتماد" : "Approve"}
        </button>
      ) : null}
      {item.status === "APPROVED" ? (
        <button
          disabled={submitting}
          onClick={() => void onExecute(item.id)}
          type="button"
        >
          {ar ? "تنفيذ" : "Execute"}
        </button>
      ) : null}
    </article>
  );
}

export default TerminationWorkflowPage;
import { toText } from "@shared/api/adapters/value-coercion";
