import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { useState } from "react";
import {
  loadSecurityEvents,
  resolveSecurityEvent,
  searchSecurityEvents,
} from "./api";
import type { SecurityEventViewModel, SecurityEventsState } from "./model";
import { SecurityEventsPage } from "./SecurityEventsPage";

export function SecurityEventsRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [risk, setRisk] = useState<string | null>(null);
  const [generation, setGeneration] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const [detail, setDetail] = useState<SecurityEventViewModel | null>(null);
  const result = useBackendResource(
    JSON.stringify([props.locale, props.scope, risk, generation]),
    (signal) =>
      risk === null
        ? loadSecurityEvents(props.locale, signal)
        : searchSecurityEvents(props.locale, risk, signal),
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
      mayResolve={
        props.session?.effectivePermissions.includes(
          "audit.security_event.resolve",
        ) ?? false
      }
      state={submitting ? { kind: "submitting" } : state}
      selectedRisk={risk}
      onRiskChange={(value) => {
        setDetail(null);
        setRisk(value);
      }}
      detail={detail}
      onSelect={setDetail}
      onCloseDetail={() => {
        setDetail(null);
      }}
      onResolve={(id) => {
        void (async () => {
          if (submitting) return;
          setSubmitting(true);
          try {
            const updated = await resolveSecurityEvent(props.locale, id);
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
