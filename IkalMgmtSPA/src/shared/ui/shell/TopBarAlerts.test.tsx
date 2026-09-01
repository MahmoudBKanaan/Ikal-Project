import {
  fireEvent,
  render,
  screen,
  waitFor,
  within,
} from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";

import { parseUtcInstant } from "@shared/api/adapters/date-time";
import { HttpTransportError } from "@shared/api/client/transport-state";
import { TopBarAlerts } from "./TopBarAlerts";
import {
  loadRecentTopBarAlerts,
  loadTopBarAlertSummary,
  resolveTopBarAlert,
} from "./top-bar-alerts-api";

vi.mock("./top-bar-alerts-api", () => ({
  loadRecentTopBarAlerts: vi.fn(),
  loadTopBarAlertSummary: vi.fn(),
  resolveTopBarAlert: vi.fn(),
}));

const alert = {
  id: "00000000-0000-4000-8000-000000000001",
  companyId: "00000000-0000-4000-8000-000000000002",
  actorUserId: null,
  eventType: "PERMISSION_PROBE",
  riskLevel: "HIGH",
  requestId: null,
  createdAt: parseUtcInstant("2030-01-01T10:00:00Z"),
  resolvedAt: null,
  resolvedBy: null,
  resolutionReason: null,
} as const;

describe("TopBarAlerts", () => {
  beforeEach(() => {
    vi.mocked(loadTopBarAlertSummary).mockReset();
    vi.mocked(loadRecentTopBarAlerts).mockReset();
    vi.mocked(resolveTopBarAlert).mockReset();
    vi.mocked(loadTopBarAlertSummary).mockResolvedValue({
      count: 2,
      generatedAt: parseUtcInstant("2030-01-01T10:01:00Z"),
    });
    vi.mocked(loadRecentTopBarAlerts).mockResolvedValue([alert]);
    vi.mocked(resolveTopBarAlert).mockResolvedValue(alert);
  });

  it("shows an authoritative badge and an accessible recent-alert panel", async () => {
    render(
      <MemoryRouter>
        <TopBarAlerts enabled locale="en" />
      </MemoryRouter>,
    );

    const trigger = await screen.findByRole("button", {
      name: "Alerts: 2 unresolved",
    });
    expect(trigger).toHaveAttribute("aria-expanded", "false");
    fireEvent.click(trigger);

    expect(
      await screen.findByRole("dialog", { name: "Security alerts" }),
    ).toBeInTheDocument();
    expect(screen.getByText("PERMISSION_PROBE")).toBeInTheDocument();
    expect(screen.getByText("HIGH")).toBeInTheDocument();
    expect(
      screen.getByRole("link", { name: "View full security log" }),
    ).toHaveAttribute("href", "/audit/security-events");
    expect(screen.getByRole("button", { name: "Close alerts" })).toHaveFocus();

    fireEvent.keyDown(document, { key: "Escape" });
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
    expect(trigger).toHaveFocus();
  });

  it("fails closed without permission and performs no backend reads", () => {
    render(
      <MemoryRouter>
        <TopBarAlerts enabled={false} locale="en" />
      </MemoryRouter>,
    );

    expect(
      screen.getByRole("button", { name: "Alerts unavailable" }),
    ).toBeDisabled();
    expect(loadTopBarAlertSummary).not.toHaveBeenCalled();
    expect(loadRecentTopBarAlerts).not.toHaveBeenCalled();
  });

  it("closes and clears the sensitive preview when permission is lost", async () => {
    const { rerender } = render(
      <MemoryRouter>
        <TopBarAlerts enabled locale="en" />
      </MemoryRouter>,
    );
    fireEvent.click(
      await screen.findByRole("button", { name: "Alerts: 2 unresolved" }),
    );
    expect(await screen.findByText("PERMISSION_PROBE")).toBeInTheDocument();

    rerender(
      <MemoryRouter>
        <TopBarAlerts enabled={false} locale="en" />
      </MemoryRouter>,
    );

    await waitFor(() => {
      expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
      expect(screen.queryByText("PERMISSION_PROBE")).not.toBeInTheDocument();
    });
  });

  it("provides explicit recovery after a safe list failure", async () => {
    vi.mocked(loadRecentTopBarAlerts)
      .mockRejectedValueOnce(
        new HttpTransportError({
          kind: "server-error",
          status: 500,
          retryAt: null,
          apiError: null,
          meta: null,
          supportIds: {
            requestId: "00000000-0000-4000-8000-000000000099",
          },
        }),
      )
      .mockResolvedValueOnce([]);
    render(
      <MemoryRouter>
        <TopBarAlerts enabled locale="en" />
      </MemoryRouter>,
    );

    fireEvent.click(
      await screen.findByRole("button", { name: "Alerts: 2 unresolved" }),
    );
    expect(await screen.findByRole("alert")).toHaveTextContent(
      "Alerts could not be loaded safely.",
    );
    expect(screen.getByRole("alert")).toHaveTextContent(
      "Failure category: integration-error (HTTP status: 500)",
    );
    expect(screen.getByRole("alert")).toHaveTextContent(
      "Request ID: 00000000-0000-4000-8000-000000000099",
    );
    fireEvent.click(screen.getByRole("button", { name: "Retry" }));

    await waitFor(() => {
      expect(
        screen.getByText("No unresolved security alerts."),
      ).toBeInTheDocument();
    });
    expect(loadRecentTopBarAlerts).toHaveBeenCalledTimes(2);
  });

  it("resolves an alert with an audited reason and refreshes the queue", async () => {
    vi.mocked(loadRecentTopBarAlerts)
      .mockResolvedValueOnce([alert])
      .mockResolvedValueOnce([]);
    vi.mocked(loadTopBarAlertSummary)
      .mockResolvedValueOnce({
        count: 1,
        generatedAt: parseUtcInstant("2030-01-01T10:01:00Z"),
      })
      .mockResolvedValueOnce({
        count: 0,
        generatedAt: parseUtcInstant("2030-01-01T10:02:00Z"),
      });
    render(
      <MemoryRouter>
        <TopBarAlerts canResolve enabled locale="en" />
      </MemoryRouter>,
    );

    fireEvent.click(
      await screen.findByRole("button", { name: "Alerts: 1 unresolved" }),
    );
    fireEvent.click(await screen.findByRole("button", { name: "Resolve" }));
    const confirmation = screen.getByRole("dialog", {
      name: "Resolve security alert",
    });
    expect(confirmation).toHaveClass("confirmation-dialog");
    expect(confirmation).toHaveAttribute("data-tone", "security");
    const reasonInput = within(confirmation).getByRole("textbox", {
      name: "Resolution reason",
    });
    expect(reasonInput).toHaveAttribute("maxlength", "500");
    expect(reasonInput.getAttribute("placeholder")).toContain(
      "Reviewed the attempts",
    );
    expect(
      within(confirmation).getByText(/Summarize the finding and mitigation/u),
    ).toBeVisible();
    fireEvent.change(reasonInput, {
      target: { value: "Reviewed and contained" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Resolve alert" }));

    await waitFor(() => {
      expect(resolveTopBarAlert).toHaveBeenCalledWith(
        "en",
        alert.id,
        "Reviewed and contained",
      );
      expect(screen.getByText("No unresolved security alerts.")).toBeVisible();
    });
    expect(
      screen.getByRole("button", { name: "Alerts: 0 unresolved" }),
    ).toBeVisible();
  });
});
