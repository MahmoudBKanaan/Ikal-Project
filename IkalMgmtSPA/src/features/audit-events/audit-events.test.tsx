import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { AuditEventsPage } from "./AuditEventsPage";
import { SafeStructuredViewer } from "./SafeStructuredViewer";
import { Permission } from "@shared/permissions/permission-catalogue";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import {
  adaptAuditEvent,
  adaptAuditEventDetail,
  auditEventAccess,
  auditDetailsViewerPolicy,
  auditEventOperations,
  auditEventPermissions,
  auditExportPolicy,
  auditSupportReferencePolicy,
  auditViewerContract,
  auditEventsDisplayPolicy,
  auditEventsPrivacyPolicy,
  auditEventsQueryKey,
  auditEventsScopePolicy,
  parseSafeAuditDetails,
} from "./model";

const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

const event = adaptAuditEvent({
  id: "00000000-0000-4000-8000-000000000001",
  ikalCompanyId: "00000000-0000-4000-8000-000000000002",
  legalEntityId: "00000000-0000-4000-8000-000000000003",
  brandId: "00000000-0000-4000-8000-000000000004",
  actorUserId: "00000000-0000-4000-8000-000000000005",
  action: "structural.action",
  resourceType: "STRUCTURAL_RESOURCE",
  resourceId: "00000000-0000-4000-8000-000000000006",
  ipAddress: "192.0.2.1",
  userAgent: "Synthetic agent",
  requestId: "00000000-0000-4000-8000-000000000007",
  correlationId: "upstream-chain-9",
  actorDisplayNameEn: "Test Manager",
  actorDisplayNameAr: "مدير الاختبار",
  companyDisplayNameEn: "Ikal Foods",
  companyDisplayNameAr: "إيكال فودز",
  legalEntityDisplayNameEn: "Ikal Operations",
  legalEntityDisplayNameAr: "عمليات إيكال",
  brandDisplayNameEn: "Lugma",
  brandDisplayNameAr: "لقمة",
  resourceDisplayNameEn: "Signature item",
  resourceDisplayNameAr: "الصنف المميز",
  detailsJson: '{"synthetic":true}',
  createdAt: "2026-07-30T10:00:00Z",
});

describe("Audit Events foundation", () => {
  it("adapts to a privacy-minimal view model", () => {
    expect(event).toMatchObject({
      action: "structural.action",
      resourceType: "STRUCTURAL_RESOURCE",
      hasDetails: true,
    });
    expect(event).not.toHaveProperty("ipAddress");
    expect(event).not.toHaveProperty("userAgent");
    expect(event).not.toHaveProperty("detailsJson");
    expect(auditEventOperations.search).toBe(
      `GET ${generatedOperationPath("searchAuditEvents")}`,
    );
    expect(auditEventOperations.export).toBe(
      `POST ${generatedOperationPath("exportAuditEvents")}`,
    );
  });

  it("accepts canonical PostgreSQL UUIDs used by deterministic company and scope seeds", () => {
    expect(
      adaptAuditEvent({
        id: "00000000-0000-0000-0000-000000000101",
        ikalCompanyId: "00000000-0000-0000-0000-000000000001",
        legalEntityId: "10000000-0000-0000-0000-000000000001",
        brandId: null,
        actorUserId: null,
        action: "audit.read",
        resourceType: "AUDIT_EVENT",
        resourceId: null,
        requestId: null,
        correlationId: null,
        detailsJson: null,
        createdAt: "2026-08-29T10:00:00Z",
      }),
    ).toMatchObject({
      id: "00000000-0000-0000-0000-000000000101",
      companyId: "00000000-0000-0000-0000-000000000001",
      legalEntityId: "10000000-0000-0000-0000-000000000001",
    });
  });

  it("guards read and export separately", () => {
    expect(auditEventPermissions.export).toBe(Permission.AuditExport);
    expect(auditEventAccess(new Set([Permission.AuditRead]))).toEqual({
      mayRead: true,
      mayExport: false,
    });
    expect(
      auditEventAccess(new Set([Permission.AuditRead, Permission.AuditExport])),
    ).toEqual({ mayRead: true, mayExport: true });
  });

  it("keys every read by five scopes and filters", () => {
    expect(
      auditEventsQueryKey(scope, {
        actorUserId: null,
        action: "structural.action",
        resourceType: null,
        resourceId: null,
        requestId: null,
        correlationId: null,
        createdFrom: null,
        createdTo: null,
        limit: 50,
        offset: 0,
      }),
    ).toEqual([
      "audit",
      "events",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
      null,
      "structural.action",
      null,
      null,
      null,
      null,
      null,
      null,
      50,
      0,
    ]);
    expect(auditEventsScopePolicy).toMatchObject({
      cacheIncludesAllFiveScopes: true,
      backendAuthorizationFinal: true,
      cancelInFlightOnChange: true,
      clearQueriesOnChange: true,
      persistentCache: false,
    });
  });

  it("declares responsive, RTL/LTR, Riyadh, and privacy boundaries", () => {
    expect(auditEventsDisplayPolicy).toMatchObject({
      desktop: "elevated-event-list",
      tablet: "responsive-event-list",
      mobile: "stacked-event-list",
      equivalentFieldsAndActions: true,
      hoverOnlyBehavior: false,
      identifiers: "resolved-to-display-labels",
      timeZone: "Asia/Riyadh",
      currency: "not-applicable-no-money-field",
    });
    expect(auditEventsPrivacyPolicy).toMatchObject({
      ipAddressInList: false,
      userAgentInList: false,
      rawDetailsJsonInList: false,
      sensitiveFilterValuesInUrl: false,
      persistentStorage: false,
      persistentQueryCache: false,
      logs: false,
      analytics: false,
      screenshotsContainRealAuditData: false,
      fixturesContainRealAuditData: false,
    });
  });

  it.each([
    ["loading", "Loading audit events"],
    ["empty", "No audit events"],
    ["filtered-empty", "No matching audit events"],
    ["permission-limited", "Access is unavailable"],
    ["not-found", "Page unavailable"],
    ["validation", "The search could not be validated"],
    ["conflict", "The server data has changed"],
    ["stale-version", "The displayed data is stale"],
    ["rate-limited", "Too many requests"],
    ["integration-error", "The service is unavailable"],
    ["offline", "You are offline"],
    ["disabled", "The module is disabled"],
    ["submitting", "Submitting search"],
  ] as const)("renders the %s state", (kind, text) => {
    render(<AuditEventsPage locale="en" scope={scope} state={{ kind }} />);
    expect(screen.getByText(text)).toBeInTheDocument();
    expect(document.querySelector("form")).not.toBeNull();
  });

  it("renders details as bounded structure and never injects markup", () => {
    const detail = adaptAuditEventDetail({
      id: "00000000-0000-4000-8000-000000000001",
      ikalCompanyId: "00000000-0000-4000-8000-000000000002",
      legalEntityId: null,
      brandId: null,
      actorUserId: "00000000-0000-4000-8000-000000000005",
      action: "structural.action",
      resourceType: "STRUCTURAL_RESOURCE",
      resourceId: "00000000-0000-4000-8000-000000000006",
      requestId: null,
      correlationId: "upstream-chain-9",
      detailsJson:
        '{"markup":"<script>unsafe()</script>","password":"secret","count":1}',
      createdAt: "2026-07-30T10:00:00Z",
    });
    render(<SafeStructuredViewer label="Details" value={detail.details} />);
    expect(screen.getByText("<script>unsafe()</script>")).toBeInTheDocument();
    expect(document.querySelector("script")).toBeNull();
    expect(screen.getByText("[REDACTED]")).toBeInTheDocument();
    expect(auditDetailsViewerPolicy).toMatchObject({
      parseJsonOnly: true,
      maskSensitiveKeys: true,
      renderAsText: true,
      dangerouslySetInnerHTML: false,
      executeMarkup: false,
    });
    expect(() => parseSafeAuditDetails("{invalid")).toThrow(
      "Invalid audit details",
    );
  });

  it("replaces UUID values in structured details with meaningful references", () => {
    const relatedId = "00000000-0000-4000-8000-000000000088";
    render(
      <SafeStructuredViewer
        label="Details"
        references={{ [relatedId]: "Lugma menu" }}
        value={{ menuId: relatedId, unknownId: event.id }}
      />,
    );
    expect(screen.getByText("Lugma menu")).toBeVisible();
    expect(screen.getByText("Related record")).toBeVisible();
    expect(screen.queryByText(relatedId)).not.toBeInTheDocument();
    expect(screen.queryByText(event.id)).not.toBeInTheDocument();
  });

  it("keeps viewer append-only and exports bounded", () => {
    expect(auditViewerContract).toMatchObject({
      appendOnly: true,
      readOnly: true,
      updateControls: false,
      deleteControls: false,
      riskMarker: "absent-from-audit-contract",
      detailDialog: "centered-material-dialog",
    });
    const exportId = "00000000-0000-4000-8000-000000000099";
    expect(auditExportPolicy).toEqual({
      enabled: true,
      endpoint: generatedOperationPath("exportAuditEvents"),
      statusEndpoint: generatedOperationPath("getReportExport", {
        path: { id: exportId },
      }).replace(exportId, "{id}"),
      permission: Permission.AuditExport,
      bounds: "server-enforced",
      confirmation: "not-required",
      auditReference: "audit.bulk_export",
    });
    expect(auditSupportReferencePolicy).toMatchObject({
      requestIdVisible: false,
      correlationIdField: "support-status-only",
      supportToolUrlTemplate: null,
      automaticExternalLink: false,
      secretsInReference: false,
    });
  });

  it("renders success in English and Arabic with human-readable references", () => {
    const { rerender } = render(
      <AuditEventsPage
        locale="en"
        scope={scope}
        state={{ kind: "success", events: [event] }}
      />,
    );
    expect(
      screen.getByRole("heading", { name: "Audit Events", level: 1 }),
    ).toBeInTheDocument();
    expect(
      screen.getAllByText("STRUCTURAL_RESOURCE · Signature item")[0],
    ).toBeVisible();
    expect(screen.getAllByText("Test Manager")[0]).toBeVisible();
    expect(screen.queryByText(event.resourceId ?? "")).not.toBeInTheDocument();
    expect(screen.queryByText(event.actorUserId ?? "")).not.toBeInTheDocument();
    rerender(
      <AuditEventsPage
        locale="ar"
        scope={scope}
        state={{ kind: "success", events: [event] }}
      />,
    );
    expect(
      screen.getByRole("heading", { name: "سجل التدقيق", level: 1 }),
    ).toBeInTheDocument();
    expect(
      screen.getAllByText("STRUCTURAL_RESOURCE · الصنف المميز")[0],
    ).toBeVisible();
    expect(screen.getAllByText("مدير الاختبار")[0]).toBeVisible();
  });

  it("opens event details in a centered Material dialog", () => {
    const detail = adaptAuditEventDetail({
      id: event.id,
      ikalCompanyId: event.companyId,
      legalEntityId: event.legalEntityId,
      brandId: event.brandId,
      actorUserId: event.actorUserId,
      action: event.action,
      resourceType: event.resourceType,
      resourceId: event.resourceId,
      requestId: event.requestId,
      correlationId: event.correlationId,
      detailsJson: '{"result":"success"}',
      createdAt: event.createdAt,
    });
    const onSelect = vi.fn();
    const onCloseDetail = vi.fn();
    render(
      <AuditEventsPage
        detail={detail}
        locale="en"
        onCloseDetail={onCloseDetail}
        onSelect={onSelect}
        scope={scope}
        state={{ kind: "success", events: [event] }}
      />,
    );

    expect(document.querySelector("table")).toBeNull();
    expect(document.querySelector(".audit-events-list-card")).not.toBeNull();
    fireEvent.click(screen.getByRole("button", { name: "View details" }));
    expect(onSelect).toHaveBeenCalledWith(event.id);
    const dialog = screen.getByRole("dialog", {
      name: "Audit event details",
    });
    expect(dialog).toHaveClass("audit-event-detail-dialog");
    expect(dialog.parentElement).toHaveClass("audit-event-detail-layer");
    expect(screen.getByText("Structured event data")).toBeVisible();
    fireEvent.click(
      screen.getByRole("button", { name: "Close details window" }),
    );
    expect(onCloseDetail).toHaveBeenCalledOnce();
  });

  it("uses human-readable audit filters and keeps technical references hidden", () => {
    render(
      <AuditEventsPage locale="en" scope={scope} state={{ kind: "empty" }} />,
    );
    for (const name of [
      "Actor",
      "Action",
      "Resource type",
      "Resource",
      "From",
      "To",
    ]) {
      expect(screen.getByLabelText(name)).toBeInTheDocument();
    }
    expect(screen.queryByLabelText("Actor ID")).not.toBeInTheDocument();
    expect(screen.queryByLabelText("Resource ID")).not.toBeInTheDocument();
    expect(screen.queryByLabelText("Request ID")).not.toBeInTheDocument();
    expect(screen.queryByLabelText("Correlation ID")).not.toBeInTheDocument();
    expect(screen.getByLabelText("Actor").tagName).toBe("SELECT");
    expect(screen.getByLabelText("Resource").tagName).toBe("SELECT");
    expect(screen.getByLabelText("Action").tagName).toBe("SELECT");
    expect(screen.getByLabelText("Resource type").tagName).toBe("SELECT");
    expect(screen.getByText(/Current scope: Company/u)).toBeInTheDocument();
  });

  it("expands and collapses the Material filter card", () => {
    render(
      <AuditEventsPage
        locale="en"
        onSearch={() => undefined}
        scope={scope}
        state={{ kind: "success", events: [event] }}
      />,
    );

    expect(
      screen.getByRole("option", { name: "structural.action" }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole("option", { name: "STRUCTURAL_RESOURCE" }),
    ).toBeInTheDocument();
    const toggle = screen.getByRole("button", { name: /Hide filters/u });
    expect(toggle).toHaveAttribute("aria-expanded", "true");
    const chevron = toggle.querySelector(".audit-filter-card__chevron");
    expect(chevron).not.toBeNull();
    expect(chevron?.querySelector("svg")).not.toBeNull();
    fireEvent.click(toggle);
    expect(screen.queryByLabelText("Actor")).not.toBeInTheDocument();
    expect(
      screen.getByRole("button", { name: /Show filters/u }),
    ).toHaveAttribute("aria-expanded", "false");
  });
});
