import { requestLifecycle } from "@shared/api/client/request-lifecycle";

import { navigateTo } from "./navigation";

describe("route navigation", () => {
  it("cancels in-flight work before changing the browser route", () => {
    const request = requestLifecycle.begin("route");
    navigateTo("/next?page=0");
    expect(request.signal.aborted).toBe(true);
    expect(window.location.pathname).toBe("/next");
  });
});
