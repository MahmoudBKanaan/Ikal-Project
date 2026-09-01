import { useState } from "react";
import { useNavigate } from "react-router-dom";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { sessionHasPermission } from "@shared/permissions/permission-set";
import { Permission } from "@shared/permissions/permission-catalogue";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { requestConfirmation } from "@shared/ui/confirmation-flow";
import {
  attendanceQueryKey,
  type AttendanceRecord,
  type AttendanceCorrection,
} from "./model";
import {
  loadAttendanceWorkspace,
  createShift,
  updateShift,
  checkIn,
  checkOut,
  requestCorrection,
  approveCorrection,
  rejectCorrection,
  type ShiftDraft,
  type CheckInDraft,
  type CorrectionDraft,
} from "./api";
import { AttendancePage, type AttendanceView } from "./AttendancePage";
export function AttendanceRuntimePage(p: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
  readonly view: AttendanceView;
  readonly shiftId: string | null;
  readonly recordId: string | null;
  readonly correctionId: string | null;
}) {
  const navigate = useNavigate();
  const [revision, setRevision] = useState(0);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const allowed = sessionHasPermission(
    p.session,
    Permission.HrAttendanceManage,
  );
  const selection = {
    shiftId: p.shiftId,
    recordId: p.recordId,
    correctionId: p.correctionId,
  };
  const result = useBackendResource(
    JSON.stringify([
      attendanceQueryKey(
        p.scope,
        p.locale,
        p.shiftId ?? p.recordId ?? p.correctionId,
      ),
      revision,
      allowed,
    ]),
    (signal) =>
      allowed
        ? loadAttendanceWorkspace(p.locale, selection, signal)
        : Promise.reject(new Error("permission-limited")),
  );
  if (!allowed)
    return <p role="alert">Attendance management permission is required.</p>;
  if (result.kind !== "success")
    return (
      <p role={result.kind === "loading" ? "status" : "alert"}>
        {result.kind === "loading"
          ? "Loading attendance…"
          : "Attendance could not be loaded."}
      </p>
    );
  const run = async <T,>(action: () => Promise<T>, to?: string) => {
    if (busy) return;
    setBusy(true);
    setError(null);
    try {
      await action();
      setRevision((v) => v + 1);
      if (to) void navigate(to);
    } catch {
      setError(
        p.locale === "ar"
          ? "تعذر تنفيذ العملية. احتُفظت المدخلات."
          : "The operation failed. Your input has been preserved.",
      );
    } finally {
      setBusy(false);
    }
  };
  const scope = p.scope.company?.label ?? "Attendance scope";
  return (
    <AttendancePage
      locale={p.locale}
      view={p.view}
      workspace={result.value}
      busy={busy}
      error={error}
      onSaveShift={(v: ShiftDraft) =>
        void run(
          () =>
            p.shiftId
              ? updateShift(p.locale, p.shiftId, v)
              : createShift(p.locale, v),
          "/hr/attendance/shifts",
        )
      }
      onCheckIn={(v: CheckInDraft) =>
        void run(() => checkIn(p.locale, v), "/hr/attendance/records")
      }
      onCheckOut={(v: AttendanceRecord) =>
        void requestConfirmation({
          title: "Check out",
          consequence:
            "Append an immutable CHECK_OUT raw event to this attendance record.",
          scope,
          execute: () => run(() => checkOut(p.locale, v.id)),
        })
      }
      onRequestCorrection={(v: CorrectionDraft) =>
        void run(
          () => requestCorrection(p.locale, v),
          "/hr/attendance/corrections",
        )
      }
      onApprove={(v: AttendanceCorrection) =>
        void requestConfirmation({
          title: "Approve attendance correction",
          consequence:
            "Apply the proposed effective times while preserving every original raw event.",
          scope,
          reason: { required: true, minimumLength: 3 },
          execute: (reason) =>
            run(
              () => approveCorrection(p.locale, v.id, reason),
              "/hr/attendance/corrections",
            ),
        })
      }
      onReject={(v: AttendanceCorrection) =>
        void requestConfirmation({
          title: "Reject attendance correction",
          consequence:
            "Reject the proposal without changing raw or effective attendance times.",
          scope,
          reason: { required: true, minimumLength: 3 },
          execute: (reason) =>
            run(
              () => rejectCorrection(p.locale, v.id, reason),
              "/hr/attendance/corrections",
            ),
        })
      }
    />
  );
}
export default AttendanceRuntimePage;
