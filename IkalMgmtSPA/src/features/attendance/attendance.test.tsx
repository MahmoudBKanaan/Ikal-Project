import { fireEvent, render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it, vi } from "vitest";
import { AttendancePage, type AttendanceView } from "./AttendancePage";
import {
  adaptAttendanceRecord,
  adaptAttendanceShift,
  adaptAttendanceCorrection,
  attendanceAdapters,
  type AttendanceWorkspace,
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

  it("adapts the bounded management page returned at runtime", () => {
    const employees = attendanceAdapters.employees({
      content: [
        {
          id: "employee-id",
          employeeNumber: "EMP-001",
          fullNameEn: "Test Employee",
          fullNameAr: "موظف تجريبي",
        },
      ],
      page: 0,
      size: 20,
      totalElements: 1,
      totalPages: 1,
    });

    expect(employees).toEqual([
      expect.objectContaining({
        id: "employee-id",
        employeeNumber: "EMP-001",
      }),
    ]);
  });

  it("retains compatibility with documented array responses", () => {
    expect(attendanceAdapters.records([])).toEqual([]);
  });

  it("covers records, shifts, corrections, and their mutation controls", () => {
    const employees = attendanceAdapters.employees({
      content: [
        {
          id: "employee-1",
          employeeNumber: "EMP-1",
          fullNameEn: "Test Employee",
          fullNameAr: "موظف",
        },
      ],
    });
    const shifts = attendanceAdapters.shifts({
      content: [
        {
          id: "shift-1",
          code: "NIGHT",
          nameEn: "Night",
          nameAr: "ليل",
          startLocalTime: "22:00:00",
          endLocalTime: "06:00:00",
          timezone: "Asia/Riyadh",
          status: "ACTIVE",
          crossesMidnight: true,
          durationMinutes: 480,
          version: 2,
          allowedActions: ["UPDATE"],
        },
      ],
    });
    const records = attendanceAdapters.records({
      content: [
        {
          id: "record-1",
          employeeId: "employee-1",
          shiftId: "shift-1",
          workDate: "2026-09-01",
          checkInEventId: "in-1",
          checkOutEventId: null,
          rawCheckInAt: "2026-09-01T19:00:00Z",
          rawCheckOutAt: null,
          effectiveCheckInAt: "2026-09-01T19:00:00Z",
          effectiveCheckOutAt: null,
          status: "OPEN",
          approvedCorrectionId: null,
          scheduledStart: "2026-09-01T19:00:00Z",
          scheduledEnd: "2026-09-02T03:00:00Z",
          crossesMidnight: true,
          exceptions: ["MISSED_CHECKOUT"],
          allowedActions: ["CHECK_OUT", "REQUEST_CORRECTION"],
        },
      ],
    });
    const corrections = attendanceAdapters.corrections({
      content: [
        {
          id: "correction-1",
          attendanceRecordId: "record-1",
          proposedCheckInAt: null,
          proposedCheckOutAt: "2026-09-02T03:00:00Z",
          requestReason: "Device missed checkout",
          status: "PENDING",
          decidedBy: null,
          decidedAt: null,
          decisionReason: null,
          allowedActions: ["APPROVE", "REJECT"],
        },
      ],
    });
    const workspace: AttendanceWorkspace = {
      employees,
      shifts,
      records,
      corrections,
      selectedShift: shifts[0] ?? null,
      selectedRecord: records[0] ?? null,
      selectedCorrection: corrections[0] ?? null,
    };
    const actions = {
      onSaveShift: vi.fn(),
      onCheckIn: vi.fn(),
      onCheckOut: vi.fn(),
      onRequestCorrection: vi.fn(),
      onApprove: vi.fn(),
      onReject: vi.fn(),
    };
    const renderView = (
      view: AttendanceView,
      overrides: Partial<AttendanceWorkspace> = {},
      locale: "ar" | "en" = "en",
    ) =>
      render(
        <MemoryRouter>
          <AttendancePage
            locale={locale}
            view={view}
            workspace={{ ...workspace, ...overrides }}
            busy={false}
            error={view === "records" ? "Temporary warning" : null}
            {...actions}
          />
        </MemoryRouter>,
      );

    let page = renderView("records");
    expect(screen.getByRole("alert")).toHaveTextContent("Temporary warning");
    fireEvent.change(screen.getByLabelText("Employee"), {
      target: { value: "employee-1" },
    });
    fireEvent.change(screen.getByLabelText("Shift"), {
      target: { value: "shift-1" },
    });
    fireEvent.submit(
      screen.getByRole("button", { name: "Check in" }).closest("form")!,
    );
    expect(actions.onCheckIn).toHaveBeenCalledWith(
      expect.objectContaining({ employeeId: "employee-1", shiftId: "shift-1" }),
    );
    page.unmount();

    page = renderView("record-detail");
    fireEvent.click(screen.getByRole("button", { name: "Check out now" }));
    fireEvent.change(screen.getByLabelText("Proposed checkout"), {
      target: { value: "2026-09-02T06:00" },
    });
    fireEvent.change(screen.getByLabelText("Reason"), {
      target: { value: "Correct device time" },
    });
    fireEvent.submit(
      screen.getByRole("button", { name: "Submit" }).closest("form")!,
    );
    expect(actions.onCheckOut).toHaveBeenCalledWith(records[0]);
    expect(actions.onRequestCorrection).toHaveBeenCalledWith(
      expect.objectContaining({
        attendanceRecordId: "record-1",
        reason: "Correct device time",
      }),
    );
    page.unmount();

    page = renderView("shifts");
    expect(screen.getByText(/cross-midnight/)).toBeInTheDocument();
    page.unmount();
    page = renderView("shift-editor");
    fireEvent.change(screen.getByLabelText("Code"), {
      target: { value: "DAY" },
    });
    fireEvent.change(screen.getByLabelText("English name"), {
      target: { value: "Day" },
    });
    fireEvent.change(screen.getByLabelText("الاسم العربي"), {
      target: { value: "نهار" },
    });
    fireEvent.change(screen.getByLabelText("Start"), {
      target: { value: "08:00" },
    });
    fireEvent.change(screen.getByLabelText("End"), {
      target: { value: "16:00" },
    });
    fireEvent.change(screen.getByLabelText("Status"), {
      target: { value: "INACTIVE" },
    });
    fireEvent.submit(
      screen.getByRole("button", { name: "Save" }).closest("form")!,
    );
    expect(actions.onSaveShift).toHaveBeenCalledWith(
      expect.objectContaining({ code: "DAY", status: "INACTIVE", version: 2 }),
    );
    page.unmount();

    page = renderView("corrections");
    expect(screen.getByText(/Device missed checkout/)).toBeInTheDocument();
    page.unmount();
    page = renderView("correction-detail");
    fireEvent.click(screen.getByRole("button", { name: "Approve" }));
    fireEvent.click(screen.getByRole("button", { name: "Reject" }));
    expect(actions.onApprove).toHaveBeenCalledWith(corrections[0]);
    expect(actions.onReject).toHaveBeenCalledWith(corrections[0]);
    page.unmount();

    page = renderView("record-detail", { selectedRecord: null });
    expect(screen.getByRole("alert")).toHaveTextContent("Record unavailable");
    page.unmount();
    page = renderView("correction-detail", { selectedCorrection: null });
    expect(screen.getByRole("alert")).toHaveTextContent(
      "Correction unavailable",
    );
    page.unmount();

    for (const arabicView of [
      "records",
      "record-detail",
      "shifts",
      "shift-editor",
      "corrections",
      "correction-detail",
    ] as const) {
      page = renderView(arabicView, {}, "ar");
      expect(
        screen.getByRole("heading", { name: "الحضور والورديات" }),
      ).toBeInTheDocument();
      page.unmount();
    }
  });
});
