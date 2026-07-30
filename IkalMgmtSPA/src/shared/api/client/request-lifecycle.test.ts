import {
  notifyRouteChange,
  RequestLifecycle,
  requestLifecycle,
  runLatest,
} from "./request-lifecycle";

describe("request lifecycle", () => {
  it("cancels a superseded request and suppresses its stale commit", () => {
    const lifecycle = new RequestLifecycle();
    const first = lifecycle.begin("orders");
    const second = lifecycle.begin("orders");
    const commits: string[] = [];

    expect(first.signal.aborted).toBe(true);
    expect(
      lifecycle.commitIfCurrent("orders", first.generation, "stale", (value) =>
        commits.push(value),
      ),
    ).toBe(false);
    expect(
      lifecycle.commitIfCurrent("orders", second.generation, "fresh", (value) =>
        commits.push(value),
      ),
    ).toBe(true);
    expect(commits).toEqual(["fresh"]);
  });

  it("cancels all active requests on a lifecycle boundary", () => {
    const lifecycle = new RequestLifecycle();
    const request = lifecycle.begin("brands");
    lifecycle.cancelAll("scope-change");
    expect(request.signal.aborted).toBe(true);
  });

  it("commits only the latest asynchronous result", async () => {
    let releaseFirst: ((value: string) => void) | undefined;
    const firstResult = new Promise<string>((resolve) => {
      releaseFirst = resolve;
    });
    const commits: string[] = [];
    const first = runLatest(
      "list",
      () => firstResult,
      (value) => commits.push(value),
    );
    const second = runLatest(
      "list",
      () => Promise.resolve("new"),
      (value) => commits.push(value),
    );

    await second;
    releaseFirst?.("old");
    expect(await first).toBe(false);
    expect(commits).toEqual(["new"]);
  });

  it("exposes a route-change boundary", () => {
    const active = requestLifecycle.begin("route-data");
    notifyRouteChange();
    expect(active.signal.aborted).toBe(true);
  });
});
