import { act, render, screen, waitFor } from "@testing-library/react";

import { BackendStatusButton } from "./BackendStatusButton";

describe("backend status", () => {
  afterEach(() => {
    vi.useRealTimers();
    vi.restoreAllMocks();
  });

  it("checks automatically and exposes the live result in both languages", async () => {
    const fetchSpy = vi
      .spyOn(globalThis, "fetch")
      .mockResolvedValue(new Response('{"status":"UP"}', { status: 200 }));
    const { rerender } = render(<BackendStatusButton locale="en" />);

    expect(screen.getByText("Backend")).toBeInTheDocument();
    await waitFor(() => {
      expect(
        screen.getByRole("status", { name: "Backend connected" }),
      ).toHaveAttribute("data-backend-status", "connected");
    });
    expect(fetchSpy).toHaveBeenCalledTimes(1);

    rerender(<BackendStatusButton locale="ar" />);
    expect(
      screen.getByRole("status", { name: "الخادم متصل" }),
    ).toBeInTheDocument();
  });

  it("refreshes the status periodically without user interaction", async () => {
    vi.useFakeTimers();
    const fetchSpy = vi
      .spyOn(globalThis, "fetch")
      .mockResolvedValueOnce(new Response('{"status":"UP"}', { status: 200 }))
      .mockResolvedValueOnce(
        new Response('{"status":"DOWN"}', { status: 503 }),
      );

    render(<BackendStatusButton locale="en" />);
    await act(async () => Promise.resolve());
    expect(
      screen.getByRole("status", { name: "Backend connected" }),
    ).toBeInTheDocument();

    await act(async () => {
      await vi.advanceTimersByTimeAsync(10_000);
    });
    expect(
      screen.getByRole("status", { name: "Backend unavailable" }),
    ).toHaveAttribute("data-backend-status", "unavailable");
    expect(fetchSpy).toHaveBeenCalledTimes(2);
  });
});
