import { render, screen } from "@testing-library/react";
import axe from "axe-core";
import { delay, http, HttpResponse } from "msw";
import { MemoryRouter, useLocation } from "react-router-dom";

import { App } from "./App";
import { Permission } from "@shared/permissions/permission-catalogue";
import { apiSuccess } from "@test/mocks/contracts";
import { server } from "@test/mocks/server";

describe("App", () => {
  it("announces the IFM foundation with client-side retained-route links", async () => {
    render(
      <MemoryRouter>
        <App />
      </MemoryRouter>,
    );

    expect(
      await screen.findByRole("heading", {
        name: "IFM application foundation",
      }),
    ).toBeInTheDocument();
    expect(
      screen.getByRole("navigation", { name: "التنقل على سطح المكتب" }),
    ).toBeInTheDocument();
    expect(
      screen
        .getAllByRole("link", { name: "الطلبات" })
        .every((link) => link.getAttribute("href") === "/orders"),
    ).toBe(true);
  });

  it("has no automatically detectable accessibility violations", async () => {
    const { container } = render(
      <MemoryRouter>
        <App />
      </MemoryRouter>,
    );
    await screen.findByRole("heading", {
      name: "IFM application foundation",
    });
    const result = await axe.run(container, {
      rules: {
        // jsdom has no canvas implementation; real contrast is enforced in Playwright.
        "color-contrast": { enabled: false },
      },
    });

    expect(result.violations, JSON.stringify(result.violations)).toHaveLength(
      0,
    );
  });

  it("retains a permitted deep link while configuration and session restore after refresh", async () => {
    server.use(
      http.get("*/actuator/health/readiness", () =>
        HttpResponse.json({ status: "UP" }),
      ),
      http.get("*/api/v1/menus", () =>
        HttpResponse.json(apiSuccess({ content: [] })),
      ),
      http.get("*/api/v1/runtime-config", async () => {
        await delay(75);
        return HttpResponse.json(
          apiSuccess({
            issuer: "http://localhost:18080/realms/ikal-dev",
            managementClientId: "ikal-management-spa",
            authorizationEndpoint:
              "http://localhost:18080/realms/ikal-dev/protocol/openid-connect/auth",
            tokenEndpoint:
              "http://localhost:18080/realms/ikal-dev/protocol/openid-connect/token",
            endSessionEndpoint:
              "http://localhost:18080/realms/ikal-dev/protocol/openid-connect/logout",
            pkceMethod: "S256",
            availableModules: ["dashboardAggregate", "menuList"],
          }),
        );
      }),
      http.get("*/api/v1/auth/session", () =>
        HttpResponse.json(
          apiSuccess({
            userId: "menu-manager",
            ikalCompanyId: "synthetic-company",
            userType: "INTERNAL",
            status: "ACTIVE",
            mfaEnabled: true,
            devControlsAvailable: false,
            effectivePermissions: [Permission.MenuRead],
            resolvedScopes: [],
          }),
        ),
      ),
    );

    render(
      <MemoryRouter initialEntries={["/menus?status=ACTIVE"]}>
        <App />
        <CurrentLocation />
      </MemoryRouter>,
    );

    expect(
      await screen.findAllByRole("link", { name: /^(Menus|القوائم)$/u }),
    ).not.toHaveLength(0);
    expect(screen.getByTestId("current-location")).toHaveTextContent(
      "/menus?status=ACTIVE",
    );
  });

  it("never replaces a protected refresh URL with the dashboard", async () => {
    const orderId = "00000000-0000-4000-8000-000000000018";
    const refreshedPath = `/orders/${orderId}?view=timeline#payment`;
    server.use(
      http.get("*/api/v1/runtime-config", () =>
        HttpResponse.json(
          apiSuccess({
            issuer: "http://localhost:18080/realms/ikal-dev",
            managementClientId: "ikal-management-spa",
            authorizationEndpoint:
              "http://localhost:18080/realms/ikal-dev/protocol/openid-connect/auth",
            tokenEndpoint:
              "http://localhost:18080/realms/ikal-dev/protocol/openid-connect/token",
            endSessionEndpoint:
              "http://localhost:18080/realms/ikal-dev/protocol/openid-connect/logout",
            pkceMethod: "S256",
            availableModules: ["dashboardAggregate", "orderDetail"],
          }),
        ),
      ),
      http.get("*/api/v1/auth/session", () =>
        HttpResponse.json(
          apiSuccess({
            userId: "dashboard-reader",
            ikalCompanyId: "synthetic-company",
            userType: "INTERNAL",
            status: "ACTIVE",
            mfaEnabled: true,
            devControlsAvailable: false,
            effectivePermissions: [Permission.AnalyticsKpiRead],
            resolvedScopes: [],
          }),
        ),
      ),
    );

    render(
      <MemoryRouter initialEntries={[refreshedPath]}>
        <App />
        <CurrentLocation />
      </MemoryRouter>,
    );

    expect(
      await screen.findByRole("heading", {
        name: /^(Page not found|الصفحة غير موجودة)$/u,
      }),
    ).toBeInTheDocument();
    expect(screen.getByTestId("current-location")).toHaveTextContent(
      refreshedPath,
    );
  });
});

function CurrentLocation() {
  const location = useLocation();
  return (
    <output data-testid="current-location">
      {location.pathname}
      {location.search}
      {location.hash}
    </output>
  );
}
