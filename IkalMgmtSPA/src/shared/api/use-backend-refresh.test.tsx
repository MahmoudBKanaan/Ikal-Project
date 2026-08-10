import { act, render, screen } from "@testing-library/react";
import { useBackendRefresh } from "./use-backend-refresh";

function RefreshProbe({
  intervalMs = 1_000,
}: {
  readonly intervalMs?: number;
}) {
  const generation = useBackendRefresh(intervalMs);
  return <output aria-label="refresh generation">{generation}</output>;
}

describe("automatic backend refresh", () => {
  beforeEach(() => {
    vi.useFakeTimers();
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it("refreshes visible screens on a bounded interval", () => {
    render(<RefreshProbe />);

    act(() => {
      vi.advanceTimersByTime(3_000);
    });

    expect(screen.getByLabelText("refresh generation")).toHaveTextContent("3");
  });

  it("refreshes immediately after focus and network restoration", () => {
    render(<RefreshProbe />);

    act(() => {
      window.dispatchEvent(new Event("focus"));
      window.dispatchEvent(new Event("online"));
    });

    expect(screen.getByLabelText("refresh generation")).toHaveTextContent("2");
  });
});
