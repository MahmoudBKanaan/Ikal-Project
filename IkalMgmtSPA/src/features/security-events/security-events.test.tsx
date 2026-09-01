import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { SecurityEventsPage } from "./SecurityEventsPage";
import { Permission } from "@shared/permissions/permission-catalogue";
import {
  adaptSecurityEvent,
  adaptSecurityEventList,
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

const securityEventResponse = {
  id: "00000000-0000-4000-8000-000000000001",
  ikalCompanyId: "00000000-0000-4000-8000-000000000002",
  actorUserId: "00000000-0000-4000-8000-000000000003",
  actorDisplayName: "Security Operator",
  actorEmail: "operator@ikal.test",
  eventType: "SYNTHETIC_SECURITY_EVENT",
  riskLevel: "HIGH",
  ipAddress: "192.0.2.1",
  userAgent: "Synthetic agent",
  requestId: "00000000-0000-4000-8000-000000000004",
  detailsJson: '{"synthetic":true}',
  createdAt: "2026-07-30T10:00:00Z",
  resolvedAt: null,
  resolvedBy: null,
  resolverDisplayName: null,
  resolverEmail: null,
} as const;

const securityEvent = adaptSecurityEvent(securityEventResponse);

describe("Security Events foundation", () => {
  it("adapts a privacy-minimal backend projection", () => {
    expect(securityEvent).toMatchObject({
      actorDisplayName: "Security Operator",
      actorEmail: "operator@ikal.test",
      eventType: "SYNTHETIC_SECURITY_EVENT",
      riskLevel: "HIGH",
    });
    expect(securityEvent).not.toHaveProperty("ipAddress");
    expect(securityEvent).not.toHaveProperty("userAgent");
    expect(securityEvent).not.toHaveProperty("detailsJson");
  });

  it("accepts both the declared array and transitional paged list contracts", () => {
    expect(adaptSecurityEventList([securityEventResponse])).toHaveLength(1);
    expect(
      adaptSecurityEventList({ content: [securityEventResponse] }),
    ).toHaveLength(1);
  });

  it("accepts canonical PostgreSQL UUIDs used by deterministic company seeds", () => {
    expect(
      adaptSecurityEvent({
        ...securityEventResponse,
        id: "00000000-0000-0000-0000-000000000101",
        ikalCompanyId: "00000000-0000-0000-0000-000000000001",
        actorUserId: null,
        requestId: null,
      }),
    ).toMatchObject({
      id: "00000000-0000-0000-0000-000000000101",
      companyId: "00000000-0000-0000-0000-000000000001",
    });
  });

  it("keeps read and resolve permissions independent", () => {
    expect(
      securityEventAccess(new Set([Permission.AuditSecurityRead])),
    ).toEqual({
      mayRead: true,
      mayResolve: false,
    });
    expect(
      securityEventAccess(
        new Set([
          Permission.AuditSecurityRead,
          Permission.AuditSecurityEventResolve,
        ]),
      ),
    ).toEqual({ mayRead: true, mayResolve: true });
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

  it("renders equivalent English and Arabic views with human-readable actors", () => {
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
    expect(screen.getByText("Security Operator")).toBeVisible();
    expect(screen.getByText("operator@ikal.test")).toBeVisible();
    expect(screen.queryByText(securityEvent.actorUserId ?? "")).toBeNull();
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
    expect(screen.getByText("حدث أمني تجريبي")).toBeInTheDocument();
    expect(screen.getByText("Security Operator")).toBeVisible();
    expect(screen.getAllByText("مرتفع").length).toBeGreaterThan(0);
  });

  it("expands and collapses the elevated filter card", async () => {
    const user = userEvent.setup();
    render(
      <SecurityEventsPage
        locale="en"
        onEventTypeChange={vi.fn()}
        onRiskChange={vi.fn()}
        onStatusChange={vi.fn()}
        scope={scope}
        state={{ kind: "success", events: [securityEvent] }}
      />,
    );

    expect(
      screen.getByRole("heading", { name: "Filter security events" }),
    ).toBeInTheDocument();
    const toggle = screen.getByRole("button", { name: /Hide filters/u });
    expect(toggle).toHaveAttribute("aria-expanded", "true");
    expect(screen.getByLabelText("Event type")).toBeInTheDocument();
    const riskGroup = screen.getByRole("group", { name: "Risk level" });
    expect(riskGroup.closest(".security-event-risk-fieldset")).toContainElement(
      screen.getByRole("heading", { name: "Risk level" }),
    );

    await user.click(toggle);

    expect(
      screen.getByRole("button", { name: /Show filters/u }),
    ).toHaveAttribute("aria-expanded", "false");
    expect(screen.queryByLabelText("Event type")).not.toBeInTheDocument();
  });

  it("opens and closes the centered event detail dialog", async () => {
    const user = userEvent.setup();
    const close = vi.fn();
    render(
      <SecurityEventsPage
        detail={securityEvent}
        locale="en"
        onCloseDetail={close}
        scope={scope}
        state={{ kind: "success", events: [securityEvent] }}
      />,
    );

    expect(
      screen.getByRole("dialog", { name: "Security event details" }),
    ).toHaveClass("security-event-detail-dialog");
    expect(screen.getByText("User ID:")).toBeVisible();
    expect(screen.getByText(securityEvent.actorUserId ?? "")).toBeVisible();
    await user.click(
      screen.getByRole("button", { name: "Close details window" }),
    );
    expect(close).toHaveBeenCalledOnce();
  });

  it("shows a human-readable resolver while preserving its audit identifier in details", () => {
    const resolved = adaptSecurityEvent({
      ...securityEventResponse,
      resolvedAt: "2026-07-30T10:05:00Z",
      resolvedBy: "00000000-0000-4000-8000-000000000005",
      resolverDisplayName: "Maha Al-Salem",
      resolverEmail: "maha@ikal.test",
      resolutionReason: "Reviewed and contained",
    });

    render(
      <SecurityEventsPage
        detail={resolved}
        locale="en"
        scope={scope}
        state={{ kind: "success", events: [resolved] }}
      />,
    );

    expect(screen.getAllByText("Maha Al-Salem")).toHaveLength(2);
    expect(screen.getAllByText("maha@ikal.test")).toHaveLength(2);
    expect(screen.getByText(resolved.resolvedBy ?? "")).toBeVisible();
  });

  it("uses a validated Material resolution form", async () => {
    const user = userEvent.setup();
    const resolve = vi.fn();
    render(
      <SecurityEventsPage
        locale="en"
        mayResolve
        onResolve={resolve}
        scope={scope}
        state={{ kind: "success", events: [securityEvent] }}
      />,
    );

    await user.click(screen.getByRole("button", { name: "Mark resolved" }));
    const dialog = screen.getByRole("dialog", { name: "Confirm resolution" });
    const confirm = screen.getByRole("button", { name: "Confirm resolution" });
    expect(dialog).toHaveClass("security-resolution-dialog");
    expect(confirm).toBeDisabled();

    await user.type(
      screen.getByPlaceholderText("Describe the action taken and the outcome"),
      "Reviewed and contained",
    );
    expect(confirm).toBeEnabled();
    await user.click(confirm);

    expect(resolve).toHaveBeenCalledWith(
      securityEvent.id,
      "Reviewed and contained",
    );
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
