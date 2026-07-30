import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";

import { HighRiskSuccessConfirmation } from "./HighRiskSuccessConfirmation";
import { QueryErrorState } from "./ErrorStates";
import type { TransportFailureState } from "@shared/api/client/transport-state";
import { ServerNotificationBadge } from "@shared/ui/ServerNotificationBadge";
import { parseServerNotificationAggregate } from "@shared/ui/server-notification-aggregate";

it("shows one dismissible toast and retains high-risk confirmation", async () => {
  const user = userEvent.setup();
  render(
    <HighRiskSuccessConfirmation
      receipt={{
        receiptId: "receipt-42",
        message: "User access was disabled.",
        completedAt: "2030-01-01T00:00:00Z",
      }}
    />,
  );
  expect(screen.getByRole("status")).toHaveTextContent(
    "User access was disabled.",
  );
  await user.click(
    screen.getByRole("button", { name: "Dismiss success notification" }),
  );
  expect(screen.queryByRole("status")).not.toBeInTheDocument();
  expect(
    screen.getByRole("region", { name: "Action confirmation" }),
  ).toHaveTextContent("receipt-42");
});

it("never renders raw backend diagnostics while showing safe support IDs", () => {
  const failure: TransportFailureState = {
    kind: "server-error",
    status: 500,
    retryAt: null,
    apiError: {
      code: "INTERNAL",
      message: "SQL SELECT token=secret",
      messageAr: null,
      details: ["stack trace"],
      fieldErrors: [],
    },
    meta: null,
    supportIds: {
      requestId: "00000000-0000-4000-8000-000000000001",
      correlationId: "10000000-0000-4000-8000-000000000001",
    },
  };
  render(<QueryErrorState failure={failure} />);
  expect(screen.queryByText(/SQL|secret|stack trace/u)).not.toBeInTheDocument();
  expect(screen.getByText(/Request reference:/u)).toBeInTheDocument();
  expect(screen.getByText(/Correlation reference:/u)).toBeInTheDocument();
});

describe("notification aggregates", () => {
  it("renders a validated server aggregate", () => {
    const aggregate = parseServerNotificationAggregate({
      count: 7,
      generatedAt: "2030-01-01T00:00:00Z",
    });
    render(<ServerNotificationBadge aggregate={aggregate} label="Alerts" />);
    expect(screen.getByLabelText("Alerts: 7")).toHaveTextContent("7");
  });

  it("rejects inferred or malformed counts", () => {
    expect(() =>
      parseServerNotificationAggregate({
        count: -1,
        generatedAt: "not-a-date",
      }),
    ).toThrow("Notification aggregate contract is invalid");
  });
});
