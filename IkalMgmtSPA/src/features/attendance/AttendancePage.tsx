import { useState } from "react";
import { Link } from "react-router-dom";
import { PageMeta } from "@shared/ui/PageMeta";
import { parseRiyadhLocalDateTime } from "@shared/api/adapters/date-time";
import { operationalValueLabel } from "@shared/localization/operational-value-label";
import type {
  AttendanceWorkspace,
  AttendanceRecord,
  AttendanceCorrection,
} from "./model";
import type { ShiftDraft, CheckInDraft, CorrectionDraft } from "./api";
export type AttendanceView =
  | "records"
  | "record-detail"
  | "shifts"
  | "shift-editor"
  | "corrections"
  | "correction-detail";
export function AttendancePage(p: {
  readonly locale: "ar" | "en";
  readonly view: AttendanceView;
  readonly workspace: AttendanceWorkspace;
  readonly busy: boolean;
  readonly error: string | null;
  readonly onSaveShift: (v: ShiftDraft) => void;
  readonly onCheckIn: (v: CheckInDraft) => void;
  readonly onCheckOut: (v: AttendanceRecord) => void;
  readonly onRequestCorrection: (v: CorrectionDraft) => void;
  readonly onApprove: (v: AttendanceCorrection) => void;
  readonly onReject: (v: AttendanceCorrection) => void;
}) {
  const ar = p.locale === "ar";
  return (
    <section aria-labelledby="attendance-title">
      <PageMeta
        title={ar ? "الحضور" : "Attendance"}
        breadcrumbs={
          ar
            ? ["الرئيسية", "الموارد البشرية", "الحضور"]
            : ["Home", "HR", "Attendance"]
        }
      />
      <h1 id="attendance-title">
        {ar ? "الحضور والورديات" : "Attendance and shifts"}
      </h1>
      <nav aria-label={ar ? "أقسام الحضور" : "Attendance sections"}>
        <Link to="/hr/attendance/records">{ar ? "السجلات" : "Records"}</Link>
        {" · "}
        <Link to="/hr/attendance/shifts">{ar ? "الورديات" : "Shifts"}</Link>
        {" · "}
        <Link to="/hr/attendance/corrections">
          {ar ? "التصحيحات" : "Corrections"}
        </Link>
      </nav>
      {p.error ? <p role="alert">{p.error}</p> : null}
      {p.view === "shifts" ? (
        <ShiftList {...p} />
      ) : p.view === "shift-editor" ? (
        <ShiftEditor {...p} />
      ) : p.view === "corrections" ? (
        <CorrectionList {...p} />
      ) : p.view === "correction-detail" ? (
        <CorrectionDetail {...p} />
      ) : p.view === "record-detail" ? (
        <RecordDetail {...p} />
      ) : (
        <RecordList {...p} />
      )}
    </section>
  );
}
function ShiftList(p: Parameters<typeof AttendancePage>[0]) {
  const ar = p.locale === "ar";
  return (
    <section>
      <h2>{ar ? "الورديات" : "Shifts"}</h2>
      <Link to="/hr/attendance/shifts/new">
        {ar ? "وردية جديدة" : "New shift"}
      </Link>
      <table>
        <thead>
          <tr>
            <th>{ar ? "الرمز" : "Code"}</th>
            <th>{ar ? "الوقت" : "Time"}</th>
            <th>{ar ? "المدة" : "Duration"}</th>
            <th>{ar ? "الإجراء" : "Action"}</th>
          </tr>
        </thead>
        <tbody>
          {p.workspace.shifts.map((s) => (
            <tr key={s.id}>
              <td>
                <bdi>{s.code}</bdi>
              </td>
              <td>
                <bdi>
                  {s.startLocalTime}–{s.endLocalTime}
                </bdi>
                {s.crossesMidnight
                  ? ` (${ar ? "يعبر منتصف الليل" : "cross-midnight"})`
                  : ""}
              </td>
              <td>{s.durationMinutes} min</td>
              <td>
                <Link to={`/hr/attendance/shifts/${s.id}/edit`}>
                  {ar ? "تعديل" : "Edit"}
                </Link>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  );
}
function ShiftEditor(p: Parameters<typeof AttendancePage>[0]) {
  const s = p.workspace.selectedShift,
    ar = p.locale === "ar";
  const [code, setCode] = useState(s?.code ?? "");
  const [nameEn, setNameEn] = useState(s?.nameEn ?? "");
  const [nameAr, setNameAr] = useState(s?.nameAr ?? "");
  const [start, setStart] = useState(s?.startLocalTime.slice(0, 5) ?? "09:00");
  const [end, setEnd] = useState(s?.endLocalTime.slice(0, 5) ?? "17:00");
  const [status, setStatus] = useState<"ACTIVE" | "INACTIVE">(
    s?.status ?? "ACTIVE",
  );
  return (
    <form
      onSubmit={(e) => {
        e.preventDefault();
        p.onSaveShift({
          code,
          nameEn,
          nameAr,
          startLocalTime: start,
          endLocalTime: end,
          status,
          version: s?.version ?? null,
        });
      }}
    >
      <h2>
        {s
          ? ar
            ? "تعديل الوردية"
            : "Edit shift"
          : ar
            ? "وردية جديدة"
            : "New shift"}
      </h2>
      <label>
        {ar ? "الرمز" : "Code"}
        <input
          required
          value={code}
          onChange={(e) => {
            setCode(e.target.value);
          }}
        />
      </label>
      <label>
        English name
        <input
          required
          value={nameEn}
          onChange={(e) => {
            setNameEn(e.target.value);
          }}
        />
      </label>
      <label>
        الاسم العربي
        <input
          required
          dir="rtl"
          value={nameAr}
          onChange={(e) => {
            setNameAr(e.target.value);
          }}
        />
      </label>
      <label>
        {ar ? "البداية" : "Start"}
        <input
          type="time"
          required
          value={start}
          onChange={(e) => {
            setStart(e.target.value);
          }}
        />
      </label>
      <label>
        {ar ? "النهاية" : "End"}
        <input
          type="time"
          required
          value={end}
          onChange={(e) => {
            setEnd(e.target.value);
          }}
        />
      </label>
      <p>
        {end <= start
          ? ar
            ? "تنتهي الوردية في اليوم التالي."
            : "This shift ends on the following day."
          : null}
      </p>
      <label className="md-select-control">
        <span className="visually-hidden">{ar ? "الحالة" : "Status"}</span>
        <select
          aria-label={ar ? "الحالة" : "Status"}
          value={status}
          onChange={(e) => {
            setStatus(e.target.value as typeof status);
          }}
        >
          <option value="ACTIVE">{operationalValueLabel("ACTIVE", ar)}</option>
          <option value="INACTIVE">
            {operationalValueLabel("INACTIVE", ar)}
          </option>
        </select>
      </label>
      <button disabled={p.busy || start === end} type="submit">
        {ar ? "حفظ" : "Save"}
      </button>
    </form>
  );
}
function RecordList(p: Parameters<typeof AttendancePage>[0]) {
  const ar = p.locale === "ar";
  const [employeeId, setEmployee] = useState("");
  const [shiftId, setShift] = useState("");
  const [workDate, setDate] = useState(new Date().toISOString().slice(0, 10));
  return (
    <section>
      <h2>{ar ? "سجلات الحضور" : "Attendance records"}</h2>
      <form
        onSubmit={(e) => {
          e.preventDefault();
          p.onCheckIn({
            employeeId,
            shiftId,
            workDate,
            occurredAt: new Date().toISOString(),
          });
        }}
      >
        <h3>{ar ? "تسجيل دخول" : "Check in"}</h3>
        <label>
          {ar ? "الموظف" : "Employee"}
          <select
            required
            value={employeeId}
            onChange={(e) => {
              setEmployee(e.target.value);
            }}
          >
            <option value="">{ar ? "اختر" : "Select"}</option>
            {p.workspace.employees.map((v) => (
              <option key={v.id} value={v.id}>
                {ar ? v.fullNameAr : v.fullNameEn} — {v.employeeNumber}
              </option>
            ))}
          </select>
        </label>
        <label>
          {ar ? "الوردية" : "Shift"}
          <select
            required
            value={shiftId}
            onChange={(e) => {
              setShift(e.target.value);
            }}
          >
            <option value="">{ar ? "اختر" : "Select"}</option>
            {p.workspace.shifts
              .filter((v) => v.status === "ACTIVE")
              .map((v) => (
                <option key={v.id} value={v.id}>
                  {ar ? v.nameAr : v.nameEn} ({v.startLocalTime}–
                  {v.endLocalTime})
                </option>
              ))}
          </select>
        </label>
        <label>
          {ar ? "تاريخ العمل" : "Work date"}
          <input
            required
            type="date"
            value={workDate}
            onChange={(e) => {
              setDate(e.target.value);
            }}
          />
        </label>
        <button disabled={p.busy} type="submit">
          {ar ? "دخول" : "Check in"}
        </button>
      </form>
      <table>
        <thead>
          <tr>
            <th>{ar ? "التاريخ" : "Date"}</th>
            <th>{ar ? "الموظف" : "Employee"}</th>
            <th>{ar ? "الحالة" : "Status"}</th>
            <th>{ar ? "الاستثناءات" : "Exceptions"}</th>
            <th>{ar ? "التفاصيل" : "Detail"}</th>
          </tr>
        </thead>
        <tbody>
          {p.workspace.records.map((v) => (
            <tr key={v.id}>
              <td>{v.workDate}</td>
              <td>{employee(p.workspace, v.employeeId, ar)}</td>
              <td>{operationalValueLabel(v.status, ar)}</td>
              <td>
                {v.exceptions
                  .map((exception) => operationalValueLabel(exception, ar))
                  .join(", ") || "—"}
              </td>
              <td>
                <Link to={`/hr/attendance/records/${v.id}`}>
                  {ar ? "فتح" : "Open"}
                </Link>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  );
}
function RecordDetail(p: Parameters<typeof AttendancePage>[0]) {
  const v = p.workspace.selectedRecord,
    ar = p.locale === "ar";
  const [checkIn, setIn] = useState("");
  const [checkOut, setOut] = useState("");
  const [reason, setReason] = useState("");
  if (!v)
    return <p role="alert">{ar ? "السجل غير متاح" : "Record unavailable"}</p>;
  return (
    <article>
      <h2>{ar ? "تفاصيل الحضور" : "Attendance detail"}</h2>
      <dl>
        <dt>{ar ? "الموظف" : "Employee"}</dt>
        <dd>{employee(p.workspace, v.employeeId, ar)}</dd>
        <dt>{ar ? "الوردية" : "Shift"}</dt>
        <dd>{shift(p.workspace, v.shiftId, ar)}</dd>
        <dt>{ar ? "المجدول" : "Scheduled"}</dt>
        <dd>
          <bdi>
            {v.scheduledStart} — {v.scheduledEnd}
          </bdi>
        </dd>
        <dt>{ar ? "الأحداث الخام" : "Immutable raw events"}</dt>
        <dd>
          <bdi>
            {v.rawCheckInAt} — {v.rawCheckOutAt ?? "OPEN"}
          </bdi>
        </dd>
        <dt>{ar ? "الوقت الفعال" : "Effective time"}</dt>
        <dd>
          <bdi>
            {v.effectiveCheckInAt} — {v.effectiveCheckOutAt ?? "OPEN"}
          </bdi>
        </dd>
        <dt>{ar ? "الاستثناءات" : "Exceptions"}</dt>
        <dd>{v.exceptions.join(", ") || "—"}</dd>
      </dl>
      {v.allowedActions.includes("CHECK_OUT") ? (
        <button
          disabled={p.busy}
          onClick={() => {
            p.onCheckOut(v);
          }}
        >
          {ar ? "تسجيل خروج الآن" : "Check out now"}
        </button>
      ) : null}
      <form
        onSubmit={(e) => {
          e.preventDefault();
          p.onRequestCorrection({
            attendanceRecordId: v.id,
            proposedCheckInAt: localIso(checkIn),
            proposedCheckOutAt: localIso(checkOut),
            reason,
          });
        }}
      >
        <h3>{ar ? "طلب تصحيح" : "Request correction"}</h3>
        <label>
          {ar ? "دخول مقترح" : "Proposed check-in"}
          <input
            type="datetime-local"
            value={checkIn}
            onChange={(e) => {
              setIn(e.target.value);
            }}
          />
        </label>
        <label>
          {ar ? "خروج مقترح" : "Proposed checkout"}
          <input
            type="datetime-local"
            value={checkOut}
            onChange={(e) => {
              setOut(e.target.value);
            }}
          />
        </label>
        <label>
          {ar ? "السبب" : "Reason"}
          <textarea
            required
            minLength={3}
            value={reason}
            onChange={(e) => {
              setReason(e.target.value);
            }}
          />
        </label>
        <button disabled={p.busy || (!checkIn && !checkOut)} type="submit">
          {ar ? "إرسال" : "Submit"}
        </button>
      </form>
    </article>
  );
}
function CorrectionList(p: Parameters<typeof AttendancePage>[0]) {
  const ar = p.locale === "ar";
  return (
    <section>
      <h2>{ar ? "تصحيحات الحضور" : "Attendance corrections"}</h2>
      <ul>
        {p.workspace.corrections.map((v) => (
          <li key={v.id}>
            <Link to={`/hr/attendance/corrections/${v.id}`}>
              {operationalValueLabel(v.status, ar)} — {v.requestReason}
            </Link>
          </li>
        ))}
      </ul>
    </section>
  );
}
function CorrectionDetail(p: Parameters<typeof AttendancePage>[0]) {
  const v = p.workspace.selectedCorrection,
    ar = p.locale === "ar";
  if (!v)
    return (
      <p role="alert">{ar ? "التصحيح غير متاح" : "Correction unavailable"}</p>
    );
  return (
    <article>
      <h2>{ar ? "تفاصيل التصحيح" : "Correction detail"}</h2>
      <p>{v.requestReason}</p>
      <p>
        <bdi>
          {v.proposedCheckInAt ?? "—"} — {v.proposedCheckOutAt ?? "—"}
        </bdi>
      </p>
      <p>
        {operationalValueLabel(v.status, ar)}
        {v.decisionReason ? ` — ${v.decisionReason}` : ""}
      </p>
      {v.allowedActions.includes("APPROVE") ? (
        <button
          disabled={p.busy}
          onClick={() => {
            p.onApprove(v);
          }}
        >
          {ar ? "اعتماد" : "Approve"}
        </button>
      ) : null}
      {v.allowedActions.includes("REJECT") ? (
        <button
          disabled={p.busy}
          onClick={() => {
            p.onReject(v);
          }}
        >
          {ar ? "رفض" : "Reject"}
        </button>
      ) : null}
    </article>
  );
}
const employee = (w: AttendanceWorkspace, id: string, ar: boolean) => {
  const v = w.employees.find((x) => x.id === id);
  return v ? (ar ? v.fullNameAr : v.fullNameEn) : id;
};
const shift = (w: AttendanceWorkspace, id: string, ar: boolean) => {
  const v = w.shifts.find((x) => x.id === id);
  return v ? (ar ? v.nameAr : v.nameEn) : id;
};
const localIso = (v: string) => (v ? parseRiyadhLocalDateTime(v) : null);
export default AttendancePage;
