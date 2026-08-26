import { act, render } from "@testing-library/react";
import { requestLifecycle } from "./client/request-lifecycle";
import { useBoundedPolling } from "./use-bounded-polling";

function PollProbe({
  poll,
  terminal = false,
  pollingKey = "probe",
}: {
  readonly poll: () => void;
  readonly terminal?: boolean;
  readonly pollingKey?: string;
}) {
  useBoundedPolling({
    key: pollingKey,
    enabled: true,
    terminal,
    intervalMs: 1_000,
    maximumAttempts: 5,
    poll,
  });
  return null;
}

describe("bounded polling lifecycle", () => {
  let visibility: DocumentVisibilityState;

  beforeEach(() => {
    vi.useFakeTimers();
    visibility = "visible";
    vi.spyOn(document, "visibilityState", "get").mockImplementation(
      () => visibility,
    );
  });

  afterEach(() => {
    requestLifecycle.cancelAll("route-change");
    vi.restoreAllMocks();
    vi.useRealTimers();
  });

  it("stops while hidden and starts a fresh bound when visible", async () => {
    const poll = vi.fn();
    render(<PollProbe poll={poll} />);
    await act(async () => {
      await vi.advanceTimersByTimeAsync(1_000);
    });
    visibility = "hidden";
    act(() => {
      document.dispatchEvent(new Event("visibilitychange"));
    });
    await act(async () => {
      await vi.advanceTimersByTimeAsync(3_000);
    });
    expect(poll).toHaveBeenCalledTimes(1);
    visibility = "visible";
    act(() => {
      document.dispatchEvent(new Event("visibilitychange"));
    });
    await act(async () => {
      await vi.advanceTimersByTimeAsync(1_000);
    });
    expect(poll).toHaveBeenCalledTimes(2);
  });

  it("stops when the resource reaches a terminal state", async () => {
    const poll = vi.fn();
    const view = render(<PollProbe poll={poll} />);
    await act(async () => {
      await vi.advanceTimersByTimeAsync(1_000);
    });
    view.rerender(<PollProbe poll={poll} terminal />);
    await act(async () => {
      await vi.advanceTimersByTimeAsync(2_000);
    });
    expect(poll).toHaveBeenCalledTimes(1);
  });

  it("terminates after the configured maximum attempts", async () => {
    const poll = vi.fn();
    render(<PollProbe poll={poll} />);
    await act(async () => {
      await vi.advanceTimersByTimeAsync(10_000);
    });
    expect(poll).toHaveBeenCalledTimes(5);
  });

  it("cancels the old run when a scope-derived polling key changes", async () => {
    const poll = vi.fn();
    const view = render(<PollProbe poll={poll} pollingKey="scope-a" />);
    await act(async () => {
      await vi.advanceTimersByTimeAsync(1_000);
    });
    view.rerender(<PollProbe poll={poll} pollingKey="scope-b" />);
    await act(async () => {
      await vi.advanceTimersByTimeAsync(1_000);
    });
    expect(poll).toHaveBeenCalledTimes(2);
  });

  it.each(["route-change", "scope-change"] as const)(
    "stops on %s lifecycle cancellation",
    async (reason) => {
      const poll = vi.fn();
      render(<PollProbe poll={poll} />);
      await act(async () => {
        await vi.advanceTimersByTimeAsync(1_000);
      });
      requestLifecycle.cancelAll(reason);
      await act(async () => {
        await vi.advanceTimersByTimeAsync(2_000);
      });
      expect(poll).toHaveBeenCalledTimes(1);
    },
  );
});
