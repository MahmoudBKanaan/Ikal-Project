import { useMemo, useState } from "react";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { useBackendResource } from "@shared/api/use-backend-resource";
import { runtimeFailureKind } from "@shared/api/runtime-failure";
import { normalizePermissionSet } from "@shared/permissions/permission-set";
import { Permission } from "@shared/permissions/permission-catalogue";
import type { CurrentScope } from "@shared/scope/current-scope";
import {
  downloadEmployeeDocument,
  loadEmployeeAssignments,
  loadEmployeeAttendance,
  loadEmployeeDetail,
  loadEmployeeDocuments,
  loadEmployeeHrRequests,
  loadEmployeeLifecycle,
  loadEmployeePayrollSummary,
  revokeEmployeeDocument,
  updateEmployeeAssignment,
} from "./api";
import { EmployeeDetailPage } from "./EmployeeDetailPage";
import {
  employeeDetailAccess,
  employeeDetailQueryKey,
  employeeDetailSectionAccess,
  type EmployeeDetailState,
  type EmployeeSectionState,
} from "./model";

export function EmployeeDetailRuntimePage(props: {
  readonly employeeId: string;
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly session: CurrentUserSession | null;
}) {
  const permissions = useMemo(
    () => normalizePermissionSet(props.session?.effectivePermissions ?? []),
    [props.session],
  );
  const baseAccess = employeeDetailAccess(permissions);
  const sectionAccess = employeeDetailSectionAccess(permissions);
  const accessSignature = JSON.stringify({
    userId: props.session?.userId ?? null,
    status: props.session?.status ?? null,
    permissions: [...permissions].sort(),
    scopes: props.session?.resolvedScopes ?? [],
  });
  const resourceKey = JSON.stringify(
    employeeDetailQueryKey(props.scope, props.employeeId, accessSignature),
  );
  const [localState, setLocalState] = useState<{
    readonly resourceKey: string;
    readonly auditAcknowledgement: "download" | "revoke" | null;
    readonly revokedDocumentIds: ReadonlySet<string>;
  }>(() => ({
    resourceKey,
    auditAcknowledgement: null,
    revokedDocumentIds: new Set(),
  }));
  const activeLocalState =
    localState.resourceKey === resourceKey
      ? localState
      : {
          resourceKey,
          auditAcknowledgement: null,
          revokedDocumentIds: new Set<string>(),
        };

  const result = useBackendResource(resourceKey, async (signal) => {
    if (!baseAccess.mayLoad) return null;

    // A concealed or denied base detail must terminate before any subordinate
    // section request can reveal whether related records exist.
    const employee = await loadEmployeeDetail(
      props.locale,
      props.employeeId,
      signal,
    );
    const [assignments, documents, attendance, hrRequests, payroll, lifecycle] =
      await Promise.all([
        loadSection(sectionAccess.assignments, signal, () =>
          loadEmployeeAssignments(props.locale, props.employeeId, signal),
        ),
        loadSection(sectionAccess.documents, signal, () =>
          loadEmployeeDocuments(props.locale, props.employeeId, signal),
        ),
        loadSection(sectionAccess.attendance, signal, () =>
          loadEmployeeAttendance(props.locale, props.employeeId, signal),
        ),
        loadSection(sectionAccess.hrRequests, signal, () =>
          loadEmployeeHrRequests(props.locale, props.employeeId, signal),
        ),
        loadSection(sectionAccess.payroll, signal, () =>
          loadEmployeePayrollSummary(props.locale, props.employeeId, signal),
        ),
        loadSection(sectionAccess.lifecycle, signal, () =>
          loadEmployeeLifecycle(props.locale, props.employeeId, signal),
        ),
      ]);
    return {
      employee,
      assignments,
      documents,
      attendance,
      hrRequests,
      payroll,
      lifecycle,
    };
  });

  const state: EmployeeDetailState = !baseAccess.mayLoad
    ? { kind: "permission-limited" }
    : result.kind === "success" && result.value !== null
      ? { kind: "success", ...result.value }
      : result.kind === "success"
        ? { kind: "permission-limited" }
        : result;

  return (
    <EmployeeDetailPage
      {...props}
      auditAcknowledgement={activeLocalState.auditAcknowledgement}
      canDownloadDocuments={sectionAccess.documentDownload}
      canEdit={permissions.has(Permission.HrEmployeeSensitiveUpdate)}
      canRevokeDocuments={sectionAccess.documentRevoke}
      revokedDocumentIds={activeLocalState.revokedDocumentIds}
      state={state}
      onDownloadDocument={async (fileId) => {
        await downloadEmployeeDocument(props.locale, fileId, (url) => {
          window.open(url, "_blank", "noopener,noreferrer");
        });
        setLocalState({
          resourceKey,
          auditAcknowledgement: "download",
          revokedDocumentIds: activeLocalState.revokedDocumentIds,
        });
      }}
      onRevokeDocument={async (documentId) => {
        await revokeEmployeeDocument(props.locale, documentId);
        setLocalState({
          resourceKey,
          auditAcknowledgement: "revoke",
          revokedDocumentIds: new Set([
            ...activeLocalState.revokedDocumentIds,
            documentId,
          ]),
        });
      }}
      onUpdateAssignment={async (assignment) => {
        await updateEmployeeAssignment(props.locale, assignment);
      }}
    />
  );
}

async function loadSection<T>(
  allowed: boolean,
  signal: AbortSignal,
  load: () => Promise<readonly T[]>,
): Promise<EmployeeSectionState<T>> {
  if (!allowed) return { kind: "permission-limited" };
  try {
    return { kind: "success", items: await load() };
  } catch (error) {
    if (signal.aborted) throw error;
    const kind = runtimeFailureKind(error);
    return { kind: kind === "not-found" ? "permission-limited" : kind };
  }
}

export default EmployeeDetailRuntimePage;
