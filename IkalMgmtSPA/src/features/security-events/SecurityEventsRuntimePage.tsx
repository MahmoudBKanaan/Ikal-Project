import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { useState } from "react";
import {
  loadSecurityEvent,
  loadSecurityEvents,
  resolveSecurityEvent,
} from "./api";
import type { SecurityEventViewModel, SecurityEventsState } from "./model";
import { SecurityEventsPage } from "./SecurityEventsPage";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";

export function SecurityEventsRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [risk, setRisk] = useState<string | null>(null);
  const [eventType, setEventType] = useState<string | null>(null);
  const [status, setStatus] = useState<string | null>(null);
  const [generation, setGeneration] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const [detail, setDetail] = useState<SecurityEventViewModel | null>(null);
  const result = useBackendResource(
    JSON.stringify([
      props.locale,
      props.scope,
      risk,
      eventType,
      status,
      generation,
    ]),
    (signal) =>
      loadSecurityEvents(
        props.locale,
        { riskLevel: risk, eventType, status },
        signal,
      ),
  );
  const state: SecurityEventsState =
    result.kind === "success"
      ? result.value.length === 0
        ? { kind: "empty" }
        : { kind: "success", events: result.value }
      : result;
  return (
    <SecurityEventsPage
      {...props}
      mayResolve={sessionHasPermission(
        props.session,
        Permission.AuditSecurityEventResolve,
      )}
      state={submitting ? { kind: "submitting" } : state}
      selectedRisk={risk}
      selectedEventType={eventType}
      selectedStatus={status}
      onRiskChange={(value) => {
        setDetail(null);
        setRisk(value);
      }}
      onEventTypeChange={(value) => {
        setDetail(null);
        setEventType(value);
      }}
      onStatusChange={(value) => {
        setDetail(null);
        setStatus(value);
      }}
      detail={detail}
      onSelect={(event) => {
        void loadSecurityEvent(props.locale, event.id).then(setDetail);
      }}
      onCloseDetail={() => {
        setDetail(null);
      }}
      onResolve={(id, reason) => {
        void (async () => {
          if (submitting) return;
          setSubmitting(true);
          try {
            const updated = await resolveSecurityEvent(
              props.locale,
              id,
              reason,
            );
            setDetail(updated);
            setGeneration((value) => value + 1);
          } finally {
            setSubmitting(false);
          }
        })();
      }}
    />
  );
}

export default SecurityEventsRuntimePage;
