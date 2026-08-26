import { describe, expect, it } from "vitest";
import {
  adaptAttendanceRecord,
  adaptAttendanceShift,
  adaptAttendanceCorrection,
} from "./model";
describe("IFM-43 attendance adapters", () => {
  it("preserves server cross-midnight and exception projections", () => {
    const shift = adaptAttendanceShift({
      id: "s",
      code: "NIGHT",
      nameEn: "Night",
      nameAr: "ليل",
      startLocalTime: "22:00:00",
      endLocalTime: "06:00:00",
      timezone: "Asia/Riyadh",
      status: "ACTIVE",
      crossesMidnight: true,
      durationMinutes: 480,
      version: 0,
      allowedActions: ["UPDATE"],
    });
    const record = adaptAttendanceRecord({
      id: "r",
      employeeId: "e",
      shiftId: "s",
      workDate: "2026-08-23",
      checkInEventId: "raw-in",
      checkOutEventId: null,
      rawCheckInAt: "2026-08-23T19:00:00Z",
      rawCheckOutAt: null,
      effectiveCheckInAt: "2026-08-23T19:00:00Z",
      effectiveCheckOutAt: null,
      status: "OPEN",
      approvedCorrectionId: null,
      scheduledStart: "2026-08-23T19:00:00Z",
      scheduledEnd: "2026-08-24T03:00:00Z",
      crossesMidnight: true,
      exceptions: ["MISSED_CHECKOUT"],
      allowedActions: ["CHECK_OUT", "REQUEST_CORRECTION"],
    });
    expect(shift.crossesMidnight).toBe(true);
    expect(shift.durationMinutes).toBe(480);
    expect(record.exceptions).toEqual(["MISSED_CHECKOUT"]);
    expect(record.rawCheckOutAt).toBeNull();
  });
  it("uses only server-provided correction decisions", () => {
    const correction = adaptAttendanceCorrection({
      id: "c",
      attendanceRecordId: "r",
      proposedCheckInAt: null,
      proposedCheckOutAt: "2026-08-24T03:00:00Z",
      requestReason: "Missed device checkout",
      status: "PENDING",
      decidedBy: null,
      decidedAt: null,
      decisionReason: null,
      allowedActions: ["APPROVE", "REJECT"],
    });
    expect(correction.allowedActions).toEqual(["APPROVE", "REJECT"]);
    expect(() =>
      adaptAttendanceCorrection({ ...correction, allowedActions: ["DELETE"] }),
    ).toThrow("invalid correction action");
  });
});
