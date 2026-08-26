import { routeRegistry } from "./route-registry";

/**
 * Compatibility projection for consumers that only need route IDs, paths, and
 * feature flags. Route policy lives exclusively in route-registry.ts.
 */
export const appRouteDefinitions = Object.freeze(
  routeRegistry.map((route) =>
    Object.freeze({
      id: route.id,
      path: route.path,
      featureFlag: route.capability,
    }),
  ),
);
