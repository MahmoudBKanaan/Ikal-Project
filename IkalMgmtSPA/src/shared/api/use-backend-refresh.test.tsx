import { act, render, screen } from "@testing-library/react";
import { useBackendRefresh } from "./use-backend-refresh";

function RefreshProbe({
  intervalMs = 1_000,
  maximumAttempts = 120,
}: {
  readonly intervalMs?: number;
  readonly maximumAttempts?: number;
}) {
  const generation = useBackendRefresh(intervalMs, maximumAttempts);
  return <output aria-label="refresh generation">{generation}</output>;
}

describe("automatic backend refresh", () => {
  beforeEach(() => {
    vi.useFakeTimers();
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it("refreshes visible screens on a bounded interval", async () => {
    render(<RefreshProbe />);

    await act(async () => {
      await vi.advanceTimersByTimeAsync(3_000);
    });

    expect(screen.getByLabelText("refresh generation")).toHaveTextContent("3");
  });

  it("stops after the configured maximum attempt count", async () => {
    render(<RefreshProbe maximumAttempts={2} />);

    await act(async () => {
      await vi.advanceTimersByTimeAsync(5_000);
    });

    expect(screen.getByLabelText("refresh generation")).toHaveTextContent("2");
  });
});
