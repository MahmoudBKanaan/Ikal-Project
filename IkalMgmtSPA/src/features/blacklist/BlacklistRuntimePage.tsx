import { useState } from "react";
import { useLocation, useNavigate } from "react-router-dom";
import type { CurrentScope } from "@shared/scope/current-scope";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";
import { caseIdFromPath, resolveRoute } from "@routes/route-config";
import {
  BlacklistPage,
  type BlacklistCustomerOptionsState,
  type BlacklistView,
} from "./BlacklistPage";
import { loadCustomers } from "../customer-list/api";
import {
  createBlacklistCase,
  loadBlacklistCase,
  loadBlacklistCases,
  runBlacklistAction,
  updateBlacklistDraft,
} from "./api";
import {
  selectedExactScope,
  type BlacklistStatus,
  type BlacklistViewState,
  type BlacklistWriteInput,
} from "./model";

export function BlacklistRuntimePage(props: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const location = useLocation();
  const navigate = useNavigate();
  const route = resolveRoute(location.pathname);
  const view: BlacklistView =
    route === "blacklist-create" || route === "blacklist-editor"
      ? "editor"
      : route === "blacklist-detail"
        ? "detail"
        : "queue";
  const caseId = caseIdFromPath(location.pathname);
  const [statusFilter, setStatusFilter] = useState<BlacklistStatus | null>(
    null,
  );
  const [generation, setGeneration] = useState(0);
  const [submitting, setSubmitting] = useState(false);
  const selectedScope = selectedExactScope(props.scope);
  const canManage =
    sessionHasPermission(props.session, Permission.BlacklistManage) ||
    sessionHasPermission(props.session, Permission.CustomerManage);
  const canReadCustomers =
    sessionHasPermission(props.session, Permission.CustomerRead) ||
    sessionHasPermission(props.session, Permission.CustomerManage);
  const queue = useBackendResource(
    JSON.stringify([props.locale, props.scope, statusFilter, generation, view]),
    (signal) =>
      view === "queue"
        ? loadBlacklistCases(
            props.locale,
            {
              scopeType: selectedScope?.type ?? null,
              scopeId: selectedScope?.id ?? null,
              status: statusFilter,
            },
            signal,
          )
        : Promise.resolve([]),
  );
  const detail = useBackendResource(
    JSON.stringify([props.locale, caseId, generation, view]),
    (signal) =>
      caseId !== null && (view === "detail" || view === "editor")
        ? loadBlacklistCase(props.locale, caseId, signal)
        : Promise.resolve(null),
  );
  const customerDirectory = useBackendResource(
    JSON.stringify([
      props.locale,
      props.scope,
      selectedScope,
      canReadCustomers,
      view,
    ]),
    (signal) =>
      view === "editor" && canReadCustomers && selectedScope !== null
        ? loadCustomers(
            props.locale,
            {
              query: "",
              status: null,
              page: 0,
              size: 100,
              sortBy: "fullName",
              sortDirection: "ASC",
            },
            signal,
          )
        : Promise.resolve(null),
  );
  const customerOptions =
    customerDirectory.kind === "success" && customerDirectory.value !== null
      ? customerDirectory.value.customers.map((customer) => ({
          id: customer.id,
          fullName: customer.fullName,
        }))
      : [];
  const customerOptionsState: BlacklistCustomerOptionsState = !canReadCustomers
    ? "permission-limited"
    : customerDirectory.kind === "loading"
      ? "loading"
      : customerDirectory.kind === "success"
        ? customerDirectory.value === null || customerOptions.length === 0
          ? "empty"
          : "success"
        : "unavailable";
  const queueState: BlacklistViewState =
    queue.kind === "success"
      ? queue.value.length === 0
        ? {
            kind: statusFilter === null ? "empty" : "filtered-empty",
          }
        : { kind: "success", cases: queue.value }
      : { kind: queue.kind };
  const detailState: BlacklistViewState =
    detail.kind === "success"
      ? detail.value === null
        ? {
            kind:
              view === "editor" && route === "blacklist-create"
                ? "success"
                : "not-found",
            cases: [],
          }
        : { kind: "success", cases: [detail.value] }
      : { kind: detail.kind };
  const run = async (operation: () => Promise<unknown>) => {
    if (submitting) return;
    setSubmitting(true);
    try {
      await operation();
      setGeneration((value) => value + 1);
    } finally {
      setSubmitting(false);
    }
  };
  return (
    <BlacklistPage
      canManage={canManage}
      customerOptions={customerOptions}
      customerOptionsState={customerOptionsState}
      editorCase={
        route === "blacklist-editor" && detail.kind === "success"
          ? detail.value
          : null
      }
      locale={props.locale}
      onFilterStatus={setStatusFilter}
      onRunAction={
        canManage
          ? (id, action, reason) =>
              run(() => runBlacklistAction(props.locale, id, action, reason))
          : undefined
      }
      onSaveDraft={
        canManage
          ? async (input: BlacklistWriteInput) => {
              await run(async () => {
                if (route === "blacklist-editor" && caseId !== null) {
                  await updateBlacklistDraft(props.locale, caseId, input);
                  void navigate(`/customers/blacklist/${caseId}`);
                  return;
                }
                const created = await createBlacklistCase(props.locale, input);
                void navigate(`/customers/blacklist/${created.id}`);
              });
            }
          : undefined
      }
      scope={props.scope}
      selected={detail.kind === "success" ? detail.value : null}
      state={
        submitting
          ? { kind: "submitting" }
          : view === "queue"
            ? queueState
            : detailState
      }
      statusFilter={statusFilter}
      submitting={submitting}
      view={view}
    />
  );
}

export default BlacklistRuntimePage;
