import { appRouteDefinitions } from "./route-definitions";
import { routeRegistry } from "./route-registry";

describe("route definitions", () => {
  it("is derived from the canonical route registry", () => {
    expect(appRouteDefinitions).toEqual(
      routeRegistry.map((route) => ({
        id: route.id,
        path: route.path,
        featureFlag: route.capability,
      })),
    );
    expect(Object.isFrozen(appRouteDefinitions)).toBe(true);
  });
});
