import { useState } from "react";
import { useNavigate } from "react-router-dom";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";
import type { CurrentScope } from "@shared/scope/current-scope";
import { requestConfirmation } from "@shared/ui/confirmation-flow";
import {
  approveWasteEvent,
  createWasteEvent,
  loadWasteWorkspace,
  rejectWasteEvent,
  updateWasteEvent,
  uploadWasteEvidence,
  type WasteDraftInput,
} from "./api";
import { wasteQueryKey, type WasteEventView } from "./model";
import { WastePage, type WasteView } from "./WastePage";

export function WasteRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
  readonly view: WasteView;
  readonly eventId: string | null;
}) {
  const navigate = useNavigate();
  const [revision, setRevision] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const canManage = sessionHasPermission(props.session, Permission.WasteManage);
  const result = useBackendResource(
    JSON.stringify([
      wasteQueryKey(props.scope, props.locale, props.eventId),
      revision,
      canManage,
    ]),
    (signal) =>
      canManage
        ? loadWasteWorkspace(props.locale, props.eventId, signal)
        : Promise.reject(new Error("permission-limited")),
  );

  if (!canManage)
    return (
      <p role="alert">
        {props.locale === "ar"
          ? "صلاحية إدارة الهدر مطلوبة."
          : "Waste management permission is required."}
      </p>
    );
  if (result.kind !== "success")
    return (
      <p
        aria-busy={result.kind === "loading"}
        role={result.kind === "loading" ? "status" : "alert"}
      >
        {props.locale === "ar"
          ? "تعذر تحميل الهدر."
          : "Waste workspace could not be loaded."}
      </p>
    );

  const run = async (
    action: () => Promise<WasteEventView>,
    destination?: string,
  ) => {
    if (submitting) return;
    setSubmitting(true);
    setError(null);
    try {
      const event = await action();
      setRevision((value) => value + 1);
      void navigate(destination ?? `/inventory/waste/${event.id}`);
    } catch {
      setError(
        props.locale === "ar"
          ? "تعذر تنفيذ العملية. احتُفظت المسودة."
          : "The operation failed. The draft has been preserved.",
      );
    } finally {
      setSubmitting(false);
    }
  };

  const scopeLabel =
    props.scope.kitchen?.label ??
    props.scope.outlet?.label ??
    props.scope.company?.label ??
    "Waste scope";
  return (
    <WastePage
      locale={props.locale}
      view={props.view}
      workspace={result.value}
      submitting={submitting}
      error={error}
      onEvidenceUpload={(file, onState) =>
        uploadWasteEvidence(props.locale, file, onState)
      }
      onSave={(input: WasteDraftInput) => {
        void run(() =>
          props.eventId === null
            ? createWasteEvent(props.locale, input)
            : updateWasteEvent(props.locale, props.eventId, input),
        );
      }}
      onApprove={(event) => {
        void requestConfirmation({
          title: "Approve waste",
          consequence: `Post an immutable WASTE movement of -${event.quantity} against the selected item, lot, and location.`,
          scope: scopeLabel,
          execute: () => run(() => approveWasteEvent(props.locale, event.id)),
        });
      }}
      onReject={(event) => {
        void requestConfirmation({
          title: "Reject waste",
          consequence: "Reject this draft without changing inventory balances.",
          scope: scopeLabel,
          reason: { required: true, minimumLength: 3 },
          execute: (reason) =>
            run(() => rejectWasteEvent(props.locale, event.id, reason)),
        });
      }}
    />
  );
}

export default WasteRuntimePage;
