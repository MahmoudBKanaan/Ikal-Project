import type { CurrentScope } from "@shared/scope/current-scope";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { useState } from "react";
import {
  loadAuditEventDetail,
  loadAuditEvents,
  searchAuditEvents,
} from "./api";
import type {
  AuditEventDetailViewModel,
  AuditViewerSearchInput,
  AuditEventsState,
} from "./model";
import { AuditEventsPage } from "./AuditEventsPage";

export function AuditEventsRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
}) {
  const [filters, setFilters] = useState<AuditViewerSearchInput | null>(null);
  const [detail, setDetail] = useState<AuditEventDetailViewModel | null>(null);
  const result = useBackendResource(
    JSON.stringify([props.locale, props.scope, filters]),
    (signal) =>
      filters === null
        ? loadAuditEvents(props.locale, signal)
        : searchAuditEvents(props.locale, filters, signal),
  );
  const state: AuditEventsState =
    result.kind === "success"
      ? result.value.length === 0
        ? { kind: "empty" }
        : { kind: "success", events: result.value }
      : result;
  return (
    <AuditEventsPage
      {...props}
      state={state}
      detail={detail}
      onSearch={(f) => {
        setDetail(null);
        setFilters(f);
      }}
      onSelect={(id) => {
        void loadAuditEventDetail(props.locale, id).then(setDetail);
      }}
      onCloseDetail={() => {
        setDetail(null);
      }}
    />
  );
}

export default AuditEventsRuntimePage;
