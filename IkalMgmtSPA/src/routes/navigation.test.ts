import { requestLifecycle } from "@shared/api/client/request-lifecycle";

import { configureRouterNavigation, navigateTo } from "./navigation";

describe("route navigation", () => {
  it("cancels in-flight work before changing the browser route", () => {
    const request = requestLifecycle.begin("route");
    const navigate = vi.fn();
    configureRouterNavigation(navigate);
    navigateTo("/next?page=0");
    expect(request.signal.aborted).toBe(true);
    expect(navigate).toHaveBeenCalledWith("/next?page=0", undefined);
    configureRouterNavigation(null);
  });
});
