import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { SecurityEventsPage } from "./SecurityEventsPage";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  adaptSecurityEvent,
  securityEventAccess,
  securityEventsDisplayPolicy,
  securityEventsPrivacyPolicy,
  securityEventsQueryKey,
  securityEventsScopePolicy,
} from "./model";

const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

const securityEvent = adaptSecurityEvent({
  id: "00000000-0000-4000-8000-000000000001",
  ikalCompanyId: "00000000-0000-4000-8000-000000000002",
  actorUserId: "00000000-0000-4000-8000-000000000003",
  eventType: "SYNTHETIC_SECURITY_EVENT",
  riskLevel: "HIGH",
  ipAddress: "192.0.2.1",
  userAgent: "Synthetic agent",
  requestId: "00000000-0000-4000-8000-000000000004",
  detailsJson: '{"synthetic":true}',
  createdAt: "2026-07-30T10:00:00Z",
  resolvedAt: null,
  resolvedBy: null,
});

describe("Security Events foundation", () => {
  it("adapts a privacy-minimal backend projection", () => {
    expect(securityEvent).toMatchObject({
      eventType: "SYNTHETIC_SECURITY_EVENT",
      riskLevel: "HIGH",
    });
    expect(securityEvent).not.toHaveProperty("ipAddress");
    expect(securityEvent).not.toHaveProperty("userAgent");
    expect(securityEvent).not.toHaveProperty("detailsJson");
  });

  it("keeps read and resolve permissions independent", () => {
    expect(
      securityEventAccess(new Set([Permission.AuditSecurityRead])),
    ).toEqual({
      mayRead: true,
      mayResolve: false,
    });
  });

  it("keys reads by every scope and backend filter", () => {
    expect(
      securityEventsQueryKey(scope, {
        actorUserId: null,
        eventType: "SYNTHETIC_SECURITY_EVENT",
        riskLevel: "HIGH",
        status: "OPEN",
        requestId: null,
        unresolvedOnly: true,
        createdFrom: null,
        createdTo: null,
        limit: 50,
        offset: 0,
      }).slice(0, 7),
    ).toEqual([
      "audit",
      "security-events",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
    ]);
    expect(securityEventsScopePolicy).toMatchObject({
      cacheIncludesAllFiveScopes: true,
      cancelInFlightOnChange: true,
      clearQueriesOnChange: true,
      persistentCache: false,
    });
  });

  it.each([
    ["loading", "Loading security events"],
    ["empty", "No security events"],
    ["filtered-empty", "No matching security events"],
    ["permission-limited", "Access is unavailable"],
    ["not-found", "Page unavailable"],
    ["validation", "The request could not be validated"],
    ["conflict", "The security event has changed"],
    ["stale-version", "The displayed data is stale"],
    ["rate-limited", "Too many requests"],
    ["integration-error", "The service is unavailable"],
    ["offline", "You are offline"],
    ["disabled", "The module is disabled"],
    ["submitting", "Submitting action"],
  ] as const)("renders the %s state", (kind, text) => {
    render(<SecurityEventsPage locale="en" scope={scope} state={{ kind }} />);
    expect(screen.getByText(text)).toBeInTheDocument();
  });

  it("renders equivalent English and Arabic views with bidi identifiers", () => {
    const { rerender } = render(
      <SecurityEventsPage
        locale="en"
        mayResolve
        scope={scope}
        state={{ kind: "success", events: [securityEvent] }}
      />,
    );
    expect(
      screen.getByRole("heading", { name: "Security Events" }),
    ).toBeInTheDocument();
    expect(
      screen.getAllByText(securityEvent.actorUserId ?? "")[0]?.tagName,
    ).toBe("BDI");
    expect(
      screen.getAllByRole("button", { name: "Mark resolved" }).length,
    ).toBeGreaterThan(0);
    rerender(
      <SecurityEventsPage
        locale="ar"
        scope={scope}
        state={{ kind: "success", events: [securityEvent] }}
      />,
    );
    expect(
      screen.getByRole("heading", { name: "أحداث الأمان" }),
    ).toBeInTheDocument();
  });

  it("declares responsive, Riyadh, and sensitive-data boundaries", () => {
    expect(securityEventsDisplayPolicy).toMatchObject({
      equivalentFieldsAndActions: true,
      hoverOnlyBehavior: false,
      identifiers: "bdi",
      timeZone: "Asia/Riyadh",
      currency: "not-applicable-no-money-field",
    });
    expect(securityEventsPrivacyPolicy).toMatchObject({
      sensitiveFilterValuesInUrl: false,
      persistentStorage: false,
      persistentQueryCache: false,
      logs: false,
      analytics: false,
      screenshotsContainRealSecurityData: false,
      fixturesContainRealSecurityData: false,
    });
  });
});
