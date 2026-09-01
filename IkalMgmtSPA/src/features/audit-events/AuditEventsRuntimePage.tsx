import type { CurrentScope } from "@shared/scope/current-scope";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { useState } from "react";
import {
  exportAuditEvents,
  loadAuditEventDetail,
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
  readonly session: CurrentUserSession | null;
}) {
  const [filters, setFilters] = useState<AuditViewerSearchInput>({
    actorUserId: "",
    action: "",
    resourceType: "",
    resourceId: "",
    requestId: "",
    correlationId: "",
    createdFrom: "",
    createdTo: "",
  });
  const [detail, setDetail] = useState<AuditEventDetailViewModel | null>(null);
  const result = useBackendResource(
    JSON.stringify([props.locale, props.scope, filters]),
    (signal) => searchAuditEvents(props.locale, props.scope, filters, signal),
  );
  const state: AuditEventsState =
    result.kind === "success"
      ? result.value.length === 0
        ? { kind: "empty" }
        : { kind: "success", events: result.value }
      : result;
  const hasBoundedExportFilter = Object.values(filters).some(
    (value) => typeof value === "string" && value.trim().length > 0,
  );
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
      {...(sessionHasPermission(props.session, Permission.AuditExport) &&
      hasBoundedExportFilter
        ? {
            onExport: () => {
              void exportAuditEvents(props.locale, props.scope, filters);
            },
          }
        : {})}
    />
  );
}

export default AuditEventsRuntimePage;
