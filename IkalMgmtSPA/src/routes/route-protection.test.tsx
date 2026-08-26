import { render, screen } from "@testing-library/react";
import { MemoryRouter, Route, Routes } from "react-router-dom";

import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { Permission } from "@shared/permissions/permission-catalogue";
import type { CurrentScope } from "@shared/scope/current-scope";
import { ProtectedRouteBoundary } from "./ProtectedRouteBoundary";
import {
  firstPermittedRoute,
  routeAcceptsCurrentScope,
  routeIsPermitted,
} from "./route-access";
import { routeRegistry } from "./route-registry";
import { generatedScopeTypes } from "@shared/scope/scope-catalogue";
import { RouteFailure } from "./RouteErrorBoundary";

const session: CurrentUserSession = {
  userId: "00000000-0000-4000-8000-000000000001",
  ikalCompanyId: "00000000-0000-4000-8000-000000000001",
  userType: "INTERNAL",
  status: "ACTIVE",
  mfaEnabled: false,
  effectivePermissions: [Permission.MenuRead],
  resolvedScopes: [],
};

const scope: CurrentScope = {
  company: null,
  legalEntity: null,
  brand: null,
  outlet: null,
  kitchen: null,
};

describe("central route protection", () => {
  it("keeps complete access metadata in the single route registry", () => {
    const detail = routeRegistry.find(({ id }) => id === "order-detail");
    expect(detail).toMatchObject({
      path: "/orders/:orderId",
      screenId: "IFM-18",
      authentication: "authenticated",
      capability: "orderDetail",
      sensitivity: "concealed",
    });
    expect(detail?.anyPermission).toContain(Permission.OrdersOrderRead);
    expect(detail?.scopes.length).toBeGreaterThan(0);
    expect(detail?.title.en).toBe("Order detail");
    expect(detail?.breadcrumbs.en).toEqual(["Home", "Order detail"]);
    expect(
      routeRegistry.every((route) =>
        route.scopes.every((type) => generatedScopeTypes.includes(type)),
      ),
    ).toBe(true);
  });

  it("redirects before a protected screen mounts when session is unresolved", () => {
    renderBoundary("/menus", null, "anonymous", {});
    expect(screen.getByText("login destination")).toBeInTheDocument();
    expect(screen.queryByText("protected content")).not.toBeInTheDocument();
  });

  it("conceals forbidden sensitive resource identifiers as not found", () => {
    renderBoundary(
      "/orders/00000000-0000-4000-8000-000000000001",
      session,
      "authenticated",
      { orderDetail: true },
    );
    expect(
      screen.getByRole("heading", { name: "Page not found" }),
    ).toBeInTheDocument();
    expect(screen.queryByText("protected content")).not.toBeInTheDocument();
  });

  it("mounts only after permission and capability checks pass", () => {
    renderBoundary("/menus", session, "authenticated", { menuList: true });
    expect(screen.getByText("protected content")).toBeInTheDocument();
  });

  it("selects the first non-parameterized permitted route", () => {
    expect(firstPermittedRoute({ menuList: true }, session)).toBe("/menus");
  });

  it("covers status, capability, permission, and scope access branches", () => {
    const menus = routeRegistry.find(({ id }) => id === "menu-list");
    const login = routeRegistry.find(({ id }) => id === "login");
    expect(menus).toBeDefined();
    expect(login).toBeDefined();
    if (menus === undefined || login === undefined) return;

    expect(
      routeIsPermitted(
        menus,
        { ...session, status: "DISABLED" },
        {
          menuList: true,
        },
      ),
    ).toBe(false);
    expect(routeIsPermitted(menus, session, {})).toBe(false);
    expect(routeIsPermitted(menus, session, { menuList: true })).toBe(true);
    expect(routeIsPermitted(login, session, {})).toBe(true);

    expect(routeAcceptsCurrentScope(menus, scope)).toBe(true);
    expect(
      routeAcceptsCurrentScope(menus, {
        ...scope,
        outlet: { id: session.userId, label: "Outlet" },
      }),
    ).toBe(true);
    expect(
      routeAcceptsCurrentScope(login, {
        ...scope,
        outlet: { id: session.userId, label: "Outlet" },
      }),
    ).toBe(false);
    expect(firstPermittedRoute({}, session)).toBe("/");
  });

  it.each([
    ["not-found", "Page not found"],
    ["permission", "Access denied"],
    ["provider", "Provider unavailable"],
    ["session-expired", "Session expired"],
    ["unexpected", "Page unavailable"],
  ] as const)("renders deterministic %s route failures", (kind, heading) => {
    render(<RouteFailure kind={kind} />);
    expect(screen.getByRole("heading", { name: heading })).toBeInTheDocument();
  });
});

function renderBoundary(
  path: string,
  currentSession: CurrentUserSession | null,
  resolution: "loading" | "authenticated" | "anonymous",
  capabilities: Readonly<Record<string, boolean>>,
) {
  return render(
    <MemoryRouter initialEntries={[path]}>
      <Routes>
        <Route
          path="*"
          element={
            <ProtectedRouteBoundary
              capabilities={capabilities}
              currentScope={scope}
              locale="en"
              session={currentSession}
              sessionResolution={resolution}
            >
              <p>protected content</p>
            </ProtectedRouteBoundary>
          }
        />
        <Route path="/auth/login" element={<p>login destination</p>} />
      </Routes>
    </MemoryRouter>,
  );
}
