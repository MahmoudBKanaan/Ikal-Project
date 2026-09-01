import type { CurrentScope } from "@shared/scope/current-scope";
import { createScopedQueryKeyFactory } from "@shared/api/query-key-factory";
export interface AttendanceEmployee {
  readonly id: string;
  readonly employeeNumber: string;
  readonly fullNameEn: string;
  readonly fullNameAr: string;
}
export interface AttendanceShift {
  readonly id: string;
  readonly code: string;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly startLocalTime: string;
  readonly endLocalTime: string;
  readonly timezone: string;
  readonly status: "ACTIVE" | "INACTIVE";
  readonly crossesMidnight: boolean;
  readonly durationMinutes: number;
  readonly version: number;
  readonly allowedActions: readonly "UPDATE"[];
}
export interface AttendanceRecord {
  readonly id: string;
  readonly employeeId: string;
  readonly shiftId: string;
  readonly workDate: string;
  readonly checkInEventId: string;
  readonly checkOutEventId: string | null;
  readonly rawCheckInAt: string;
  readonly rawCheckOutAt: string | null;
  readonly effectiveCheckInAt: string;
  readonly effectiveCheckOutAt: string | null;
  readonly status: "OPEN" | "CLOSED";
  readonly approvedCorrectionId: string | null;
  readonly scheduledStart: string;
  readonly scheduledEnd: string;
  readonly crossesMidnight: boolean;
  readonly exceptions: readonly string[];
  readonly allowedActions: readonly ("CHECK_OUT" | "REQUEST_CORRECTION")[];
}
export interface AttendanceCorrection {
  readonly id: string;
  readonly attendanceRecordId: string;
  readonly proposedCheckInAt: string | null;
  readonly proposedCheckOutAt: string | null;
  readonly requestReason: string;
  readonly status: "PENDING" | "APPROVED" | "REJECTED";
  readonly decidedBy: string | null;
  readonly decidedAt: string | null;
  readonly decisionReason: string | null;
  readonly allowedActions: readonly ("APPROVE" | "REJECT")[];
}
export interface AttendanceWorkspace {
  readonly employees: readonly AttendanceEmployee[];
  readonly shifts: readonly AttendanceShift[];
  readonly records: readonly AttendanceRecord[];
  readonly corrections: readonly AttendanceCorrection[];
  readonly selectedShift: AttendanceShift | null;
  readonly selectedRecord: AttendanceRecord | null;
  readonly selectedCorrection: AttendanceCorrection | null;
}
const obj = (v: unknown, n: string): Record<string, unknown> => {
  if (typeof v !== "object" || v === null || Array.isArray(v))
    throw new TypeError(`${n} must be an object`);
  return v as Record<string, unknown>;
};
const text = (v: unknown, n: string) => {
  if (typeof v !== "string" || v.trim() === "")
    throw new TypeError(`${n} must be text`);
  return v;
};
const opt = (v: unknown, n: string) => (v == null ? null : text(v, n));
const bool = (v: unknown, n: string) => {
  if (typeof v !== "boolean") throw new TypeError(`${n} must be boolean`);
  return v;
};
const integer = (v: unknown, n: string) => {
  if (typeof v !== "number" || !Number.isInteger(v) || v < 0)
    throw new TypeError(`${n} must be an integer`);
  return v;
};
const list = <T>(
  v: unknown,
  n: string,
  adapt: (x: unknown) => T,
): readonly T[] => {
  if (!Array.isArray(v)) throw new TypeError(`${n} must be an array`);
  return Object.freeze(v.map(adapt));
};
const collection = <T>(
  v: unknown,
  n: string,
  adapt: (x: unknown) => T,
): readonly T[] => {
  if (Array.isArray(v)) return list(v, n, adapt);
  const page = obj(v, `${n} page`);
  return list(page["content"], n, adapt);
};
export const adaptAttendanceEmployee = (v: unknown): AttendanceEmployee => {
  const x = obj(v, "employee");
  return Object.freeze({
    id: text(x["id"], "employee.id"),
    employeeNumber: text(x["employeeNumber"], "employee.number"),
    fullNameEn: text(x["fullNameEn"], "employee.nameEn"),
    fullNameAr: text(x["fullNameAr"], "employee.nameAr"),
  });
};
export const adaptAttendanceShift = (v: unknown): AttendanceShift => {
  const x = obj(v, "shift"),
    status = text(x["status"], "shift.status");
  if (status !== "ACTIVE" && status !== "INACTIVE")
    throw new TypeError("invalid shift status");
  return Object.freeze({
    id: text(x["id"], "shift.id"),
    code: text(x["code"], "shift.code"),
    nameEn: text(x["nameEn"], "shift.nameEn"),
    nameAr: text(x["nameAr"], "shift.nameAr"),
    startLocalTime: text(x["startLocalTime"], "shift.start"),
    endLocalTime: text(x["endLocalTime"], "shift.end"),
    timezone: text(x["timezone"], "shift.timezone"),
    status,
    crossesMidnight: bool(x["crossesMidnight"], "shift.crossesMidnight"),
    durationMinutes: integer(x["durationMinutes"], "shift.duration"),
    version: integer(x["version"], "shift.version"),
    allowedActions: list(
      x["allowedActions"],
      "shift.actions",
      (a): "UPDATE" => {
        if (a !== "UPDATE") throw new TypeError("invalid shift action");
        return a;
      },
    ),
  });
};
export const adaptAttendanceRecord = (v: unknown): AttendanceRecord => {
  const x = obj(v, "record"),
    status = text(x["status"], "record.status");
  if (status !== "OPEN" && status !== "CLOSED")
    throw new TypeError("invalid record status");
  return Object.freeze({
    id: text(x["id"], "record.id"),
    employeeId: text(x["employeeId"], "record.employeeId"),
    shiftId: text(x["shiftId"], "record.shiftId"),
    workDate: text(x["workDate"], "record.workDate"),
    checkInEventId: text(x["checkInEventId"], "record.checkInEventId"),
    checkOutEventId: opt(x["checkOutEventId"], "record.checkOutEventId"),
    rawCheckInAt: text(x["rawCheckInAt"], "record.rawCheckInAt"),
    rawCheckOutAt: opt(x["rawCheckOutAt"], "record.rawCheckOutAt"),
    effectiveCheckInAt: text(
      x["effectiveCheckInAt"],
      "record.effectiveCheckInAt",
    ),
    effectiveCheckOutAt: opt(
      x["effectiveCheckOutAt"],
      "record.effectiveCheckOutAt",
    ),
    status,
    approvedCorrectionId: opt(x["approvedCorrectionId"], "record.correctionId"),
    scheduledStart: text(x["scheduledStart"], "record.scheduledStart"),
    scheduledEnd: text(x["scheduledEnd"], "record.scheduledEnd"),
    crossesMidnight: bool(x["crossesMidnight"], "record.crossesMidnight"),
    exceptions: list(x["exceptions"], "record.exceptions", (a) =>
      text(a, "exception"),
    ),
    allowedActions: list(
      x["allowedActions"],
      "record.actions",
      (a): "CHECK_OUT" | "REQUEST_CORRECTION" => {
        if (a !== "CHECK_OUT" && a !== "REQUEST_CORRECTION")
          throw new TypeError("invalid record action");
        return a;
      },
    ),
  });
};
export const adaptAttendanceCorrection = (v: unknown): AttendanceCorrection => {
  const x = obj(v, "correction"),
    status = text(x["status"], "correction.status");
  if (!["PENDING", "APPROVED", "REJECTED"].includes(status))
    throw new TypeError("invalid correction status");
  return Object.freeze({
    id: text(x["id"], "correction.id"),
    attendanceRecordId: text(x["attendanceRecordId"], "correction.recordId"),
    proposedCheckInAt: opt(x["proposedCheckInAt"], "correction.checkIn"),
    proposedCheckOutAt: opt(x["proposedCheckOutAt"], "correction.checkOut"),
    requestReason: text(x["requestReason"], "correction.reason"),
    status: status as AttendanceCorrection["status"],
    decidedBy: opt(x["decidedBy"], "correction.decidedBy"),
    decidedAt: opt(x["decidedAt"], "correction.decidedAt"),
    decisionReason: opt(x["decisionReason"], "correction.decisionReason"),
    allowedActions: list(
      x["allowedActions"],
      "correction.actions",
      (a): "APPROVE" | "REJECT" => {
        if (a !== "APPROVE" && a !== "REJECT")
          throw new TypeError("invalid correction action");
        return a;
      },
    ),
  });
};
export const attendanceAdapters = {
  employees: (v: unknown) =>
    collection(v, "employees", adaptAttendanceEmployee),
  shifts: (v: unknown) => collection(v, "shifts", adaptAttendanceShift),
  records: (v: unknown) => collection(v, "records", adaptAttendanceRecord),
  corrections: (v: unknown) =>
    collection(v, "corrections", adaptAttendanceCorrection),
};
export const attendanceQueryKey = (
  scope: CurrentScope,
  locale: "ar" | "en",
  resource: string | null,
) =>
  createScopedQueryKeyFactory("attendance", "workspace")(scope, {
    locale,
    resourceId: resource,
    filters: Object.freeze({}),
  });
