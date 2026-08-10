import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { useState } from "react";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { decideHrRequest, loadHrRequests } from "./api";
import { HrRequestsPage } from "./HrRequestsPage";
import type { HrRequestsState } from "./model";

export function HrRequestsRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const [generation, setGeneration] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const result = useBackendResource(
    JSON.stringify([props.locale, props.scope, generation]),
    (signal) => loadHrRequests(props.locale, signal),
  );
  const state: HrRequestsState =
    result.kind === "success"
      ? result.value.length === 0
        ? { kind: "empty" }
        : { kind: "success", requests: result.value }
      : result.kind === "not-found"
        ? { kind: "integration-error" }
        : result;
  const decide = async (
    requestId: string,
    decision: "approve" | "reject",
  ) => {
    if (submitting) return;
    setSubmitting(true);
    try {
      await decideHrRequest(props.locale, requestId, decision);
      setGeneration((value) => value + 1);
    } finally {
      setSubmitting(false);
    }
  };
  return (
    <HrRequestsPage
      {...props}
      onApprove={(requestId) => {
        void decide(requestId, "approve");
      }}
      onReject={(requestId) => {
        void decide(requestId, "reject");
      }}
      permissions={new Set(props.session?.effectivePermissions ?? [])}
      state={submitting ? { kind: "submitting" } : state}
    />
  );
}

export default HrRequestsRuntimePage;
