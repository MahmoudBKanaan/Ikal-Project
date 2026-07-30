import { appRouteDefinitions } from "./route-definitions";

describe("route definitions", () => {
  it("contains only the intentionally available foundation route", () => {
    expect(appRouteDefinitions).toEqual([
      {
        id: "foundation",
        path: "*",
        featureFlag: null,
      },
    ]);
    expect(Object.isFrozen(appRouteDefinitions)).toBe(true);
  });
});
