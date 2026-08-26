import { render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";

import type { TransportFailureState } from "@shared/api/client/transport-state";
import { AppErrorBoundary } from "./AppErrorBoundary";
import { MutationErrorState, QueryErrorState } from "./ErrorStates";
import { getFailurePresentation } from "./failure-presentation";

function failure(kind: TransportFailureState["kind"]): TransportFailureState {
  return {
    kind,
    status: null,
    retryAt: kind === "rate-limited" ? "2030-01-01T00:00:00Z" : null,
    apiError: null,
    meta: null,
    supportIds: {},
  };
}

describe("shared error behavior", () => {
  it.each([
    ["unauthenticated", "Session expired"],
    ["permission-denied", "Unavailable"],
    ["not-found-or-concealed", "Unavailable"],
    ["conflict", "Newer data is available"],
    ["validation", "Check the highlighted fields"],
    ["rate-limited", "Too many requests"],
    ["server-error", "Service unavailable"],
    ["offline", "You are offline"],
  ] as const)("maps %s safely", (kind, title) => {
    expect(getFailurePresentation(failure(kind)).title).toBe(title);
  });

  it("allows explicit query retry but never generic mutation retry", () => {
    const retry = vi.fn();
    const { rerender } = render(
      <QueryErrorState failure={failure("offline")} onRetry={retry} />,
    );
    expect(
      screen.getByRole("button", { name: "Try again" }),
    ).toBeInTheDocument();
    rerender(
      <MutationErrorState failure={failure("offline")} onRetry={retry} />,
    );
    expect(screen.queryByRole("button")).not.toBeInTheDocument();
  });

  it("renders cancelled requests silently", () => {
    const { container } = render(
      <QueryErrorState failure={failure("cancelled")} />,
    );
    expect(container).toBeEmptyDOMElement();
  });

  it("shows validated support references without exposing unsafe values", () => {
    render(
      <QueryErrorState
        failure={{
          ...failure("server-error"),
          supportIds: {
            requestId: "00000000-0000-4000-8000-000000000001",
            correlationId: "raw unsafe detail",
          },
        }}
      />,
    );
    expect(screen.getByLabelText("Support references")).toHaveTextContent(
      "00000000-0000-4000-8000-000000000001",
    );
    expect(screen.queryByText("raw unsafe detail")).not.toBeInTheDocument();
  });

  it("contains unexpected render failures", () => {
    function Broken(): never {
      throw new Error("sensitive raw detail");
    }
    const consoleError = vi
      .spyOn(console, "error")
      .mockImplementation(() => undefined);
    render(
      <AppErrorBoundary scope="route">
        <Broken />
      </AppErrorBoundary>,
    );
    expect(screen.getByRole("alert")).toHaveTextContent("Page unavailable");
    expect(screen.queryByText("sensitive raw detail")).not.toBeInTheDocument();
    consoleError.mockRestore();
  });
});
