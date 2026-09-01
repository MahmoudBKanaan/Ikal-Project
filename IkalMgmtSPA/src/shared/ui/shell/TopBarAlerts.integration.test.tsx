import { fireEvent, render, screen, within } from "@testing-library/react";
import { HttpResponse, http } from "msw";
import { MemoryRouter } from "react-router-dom";

import { apiSuccess } from "@test/mocks/contracts";
import { server } from "@test/mocks/server";
import { TopBarAlerts } from "./TopBarAlerts";

describe("top-bar alerts backend integration", () => {
  it("loads the aggregate and bounded unresolved list through the generated operations", async () => {
    const requests: URL[] = [];
    server.use(
      http.get("*/api/v1/dashboard", ({ request }) => {
        requests.push(new URL(request.url));
        return HttpResponse.json(
          apiSuccess({
            generatedAt: "2030-01-01T10:01:00Z",
            unresolvedSecurityAlerts: 1,
          }),
        );
      }),
      http.get("*/api/v1/audit/security-events/alerts", ({ request }) => {
        const url = new URL(request.url);
        requests.push(url);
        return HttpResponse.json(
          apiSuccess([
            {
              id: "00000000-0000-4000-8000-000000000001",
              ikalCompanyId: "00000000-0000-4000-8000-000000000002",
              actorUserId: null,
              eventType: "REVOKED_SESSION_USE",
              riskLevel: "CRITICAL",
              requestId: null,
              createdAt: "2030-01-01T10:00:00Z",
              resolvedAt: null,
              resolvedBy: null,
              resolutionReason: null,
            },
          ]),
        );
      }),
    );

    render(
      <MemoryRouter>
        <TopBarAlerts enabled locale="en" />
      </MemoryRouter>,
    );
    fireEvent.click(
      await screen.findByRole("button", { name: "Alerts: 1 unresolved" }),
    );

    expect(await screen.findByText("REVOKED_SESSION_USE")).toBeInTheDocument();
    expect(screen.getByText("CRITICAL")).toBeInTheDocument();
    expect(requests[0]?.pathname).toBe("/api/v1/dashboard");
    expect(requests[0]?.search).toBe("");
    expect(requests[1]?.pathname).toBe("/api/v1/audit/security-events/alerts");
    expect(requests[1]?.search).toBe("");
  });

  it("resolves an alert and reloads the authoritative count and queue", async () => {
    let unresolved = true;
    server.use(
      http.get("*/api/v1/dashboard", () =>
        HttpResponse.json(
          apiSuccess({
            generatedAt: "2030-01-01T10:01:00Z",
            unresolvedSecurityAlerts: unresolved ? 1 : 0,
          }),
        ),
      ),
      http.get("*/api/v1/audit/security-events/alerts", () =>
        HttpResponse.json(
          apiSuccess(
            unresolved
              ? [
                  {
                    id: "00000000-0000-4000-8000-000000000001",
                    eventType: "REVOKED_SESSION_USE",
                    riskLevel: "CRITICAL",
                    createdAt: "2030-01-01T10:00:00Z",
                  },
                ]
              : [],
          ),
        ),
      ),
      http.post(
        "*/api/v1/audit/security-events/:id/resolve",
        async ({ request }) => {
          const body = (await request.json()) as { reason?: string };
          expect(body.reason).toBe("Investigated and contained");
          unresolved = false;
          return HttpResponse.json(
            apiSuccess({
              id: "00000000-0000-4000-8000-000000000001",
              eventType: "REVOKED_SESSION_USE",
              riskLevel: "CRITICAL",
              createdAt: "2030-01-01T10:00:00Z",
            }),
          );
        },
      ),
    );

    render(
      <MemoryRouter>
        <TopBarAlerts canResolve enabled locale="en" />
      </MemoryRouter>,
    );
    fireEvent.click(
      await screen.findByRole("button", { name: "Alerts: 1 unresolved" }),
    );
    fireEvent.click(await screen.findByRole("button", { name: "Resolve" }));
    const dialog = screen.getByRole("dialog", {
      name: "Resolve security alert",
    });
    fireEvent.change(
      within(dialog).getByRole("textbox", { name: "Resolution reason" }),
      { target: { value: "Investigated and contained" } },
    );
    fireEvent.click(screen.getByRole("button", { name: "Resolve alert" }));

    expect(
      await screen.findByText("No unresolved security alerts."),
    ).toBeVisible();
    expect(
      screen.getByRole("button", { name: "Alerts: 0 unresolved" }),
    ).toBeVisible();
  });
});
