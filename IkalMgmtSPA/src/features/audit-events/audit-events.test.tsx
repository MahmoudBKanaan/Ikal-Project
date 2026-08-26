import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { AuditEventsPage } from "./AuditEventsPage";
import { SafeStructuredViewer } from "./SafeStructuredViewer";
import { Permission } from "@shared/permissions/permission-catalogue";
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
    expect(auditEventOperations.search).toBe("GET /api/v1/audit/events");
    expect(auditEventOperations.export).toBe("POST /api/v1/audit/events/exports");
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
      desktop: "table",
      tablet: "compact-scrollable-table",
      mobile: "cards",
      equivalentFieldsAndActions: true,
      hoverOnlyBehavior: false,
      identifiers: "bdi",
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
      detailsJson: '{"markup":"<script>unsafe()</script>","password":"secret","count":1}',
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

  it("keeps viewer append-only and exports bounded", () => {
    expect(auditViewerContract).toMatchObject({
      appendOnly: true,
      readOnly: true,
      updateControls: false,
      deleteControls: false,
      riskMarker: "absent-from-audit-contract",
      detailSheet: "implemented-structural",
    });
    expect(auditExportPolicy).toEqual({
      enabled: true,
      endpoint: "/api/v1/audit/events/exports",
      statusEndpoint: "/api/v1/reports/exports/{id}",
      permission: Permission.AuditExport,
      bounds: "server-enforced",
      confirmation: "not-required",
      auditReference: "audit.bulk_export",
    });
    expect(auditSupportReferencePolicy).toMatchObject({
      requestIdVisible: true,
      correlationIdField: "implemented",
      supportToolUrlTemplate: null,
      automaticExternalLink: false,
      secretsInReference: false,
    });
  });

  it("renders success in English and Arabic with bidi identifiers", () => {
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
    expect(screen.getAllByText(event.resourceId)[0]?.tagName).toBe("BDI");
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
  });

  it("exposes every canonical audit filter and the active scope", () => {
    render(<AuditEventsPage locale="en" scope={scope} state={{ kind: "empty" }} />);
    for (const name of [
      "Actor ID", "Action", "Resource type", "Resource ID", "Request ID",
      "Correlation ID", "From", "To",
    ]) {
      expect(screen.getByLabelText(name)).toBeInTheDocument();
    }
    expect(screen.getByText(/Current scope: Company/u)).toBeInTheDocument();
  });
});
