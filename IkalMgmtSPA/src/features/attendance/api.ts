import {
  generatedOperationPath,
  type GeneratedOperationId,
} from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import {
  attendanceAdapters,
  adaptAttendanceShift,
  adaptAttendanceRecord,
  adaptAttendanceCorrection,
  type AttendanceWorkspace,
  type AttendanceShift,
  type AttendanceRecord,
  type AttendanceCorrection,
} from "./model";
export interface ShiftDraft {
  readonly code: string;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly startLocalTime: string;
  readonly endLocalTime: string;
  readonly status: "ACTIVE" | "INACTIVE";
  readonly version: number | null;
}
export interface CheckInDraft {
  readonly employeeId: string;
  readonly shiftId: string;
  readonly workDate: string;
  readonly occurredAt: string;
}
export interface CorrectionDraft {
  readonly attendanceRecordId: string;
  readonly proposedCheckInAt: string | null;
  readonly proposedCheckOutAt: string | null;
  readonly reason: string;
}
async function read<T>(
  locale: ApiLocale,
  operationId: GeneratedOperationId,
  parseData: (v: unknown) => T,
  signal?: AbortSignal,
  path?: Record<string, string>,
): Promise<T> {
  return (
    await apiRequest({
      operationKey: `attendance.${operationId}`,
      path: generatedOperationPath(operationId, path ? { path } : undefined),
      locale,
      parseData,
      retryMode: "safe-read",
      ...(signal ? { signal } : {}),
    })
  ).data;
}
async function command<T>(
  locale: ApiLocale,
  operationId: GeneratedOperationId,
  method: "POST" | "PATCH",
  parseData: (v: unknown) => T,
  path?: Record<string, string>,
  body?: unknown,
): Promise<T> {
  return (
    await apiRequest({
      operationKey: `attendance.${operationId}`,
      path: generatedOperationPath(operationId, path ? { path } : undefined),
      locale,
      method,
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body ?? {}),
      idempotencyKey: crypto.randomUUID(),
      parseData,
      retryMode: "none",
    })
  ).data;
}
export async function loadAttendanceWorkspace(
  locale: ApiLocale,
  selection: {
    shiftId: string | null;
    recordId: string | null;
    correctionId: string | null;
  },
  signal?: AbortSignal,
): Promise<AttendanceWorkspace> {
  const [
    employees,
    shifts,
    records,
    corrections,
    selectedShift,
    selectedRecord,
    selectedCorrection,
  ] = await Promise.all([
    read(
      locale,
      "searchAttendanceEmployees",
      attendanceAdapters.employees,
      signal,
    ),
    read(locale, "searchAttendanceShifts", attendanceAdapters.shifts, signal),
    read(locale, "searchAttendanceRecords", attendanceAdapters.records, signal),
    read(
      locale,
      "searchAttendanceCorrections",
      attendanceAdapters.corrections,
      signal,
    ),
    selection.shiftId
      ? read(locale, "getAttendanceShift", adaptAttendanceShift, signal, {
          id: selection.shiftId,
        })
      : null,
    selection.recordId
      ? read(locale, "getAttendanceRecord", adaptAttendanceRecord, signal, {
          id: selection.recordId,
        })
      : null,
    selection.correctionId
      ? read(
          locale,
          "getAttendanceCorrection",
          adaptAttendanceCorrection,
          signal,
          { id: selection.correctionId },
        )
      : null,
  ]);
  return Object.freeze({
    employees,
    shifts,
    records,
    corrections,
    selectedShift,
    selectedRecord,
    selectedCorrection,
  });
}
export const createShift = (
  l: ApiLocale,
  v: ShiftDraft,
): Promise<AttendanceShift> =>
  command(l, "createAttendanceShift", "POST", adaptAttendanceShift, undefined, {
    ...v,
    version: undefined,
  });
export const updateShift = (
  l: ApiLocale,
  id: string,
  v: ShiftDraft,
): Promise<AttendanceShift> =>
  command(l, "updateAttendanceShift", "PATCH", adaptAttendanceShift, { id }, v);
export const checkIn = (
  l: ApiLocale,
  v: CheckInDraft,
): Promise<AttendanceRecord> =>
  command(l, "checkInAttendance", "POST", adaptAttendanceRecord, undefined, {
    ...v,
    source: "MANAGEMENT",
  });
export const checkOut = (l: ApiLocale, id: string): Promise<AttendanceRecord> =>
  command(
    l,
    "checkOutAttendance",
    "POST",
    adaptAttendanceRecord,
    { id },
    { occurredAt: new Date().toISOString(), source: "MANAGEMENT" },
  );
export const requestCorrection = (
  l: ApiLocale,
  v: CorrectionDraft,
): Promise<AttendanceCorrection> =>
  command(
    l,
    "requestAttendanceCorrection",
    "POST",
    adaptAttendanceCorrection,
    undefined,
    v,
  );
export const approveCorrection = (
  l: ApiLocale,
  id: string,
  reason: string,
): Promise<AttendanceCorrection> =>
  command(
    l,
    "approveAttendanceCorrection",
    "POST",
    adaptAttendanceCorrection,
    { id },
    { reason },
  );
export const rejectCorrection = (
  l: ApiLocale,
  id: string,
  reason: string,
): Promise<AttendanceCorrection> =>
  command(
    l,
    "rejectAttendanceCorrection",
    "POST",
    adaptAttendanceCorrection,
    { id },
    { reason },
  );
