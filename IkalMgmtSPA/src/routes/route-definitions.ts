export interface AppRouteDefinition {
  readonly id: string;
  readonly path: string;
  readonly featureFlag: string | null;
}

export const appRouteDefinitions: readonly AppRouteDefinition[] = Object.freeze(
  [
    Object.freeze({
      id: "foundation",
      path: "*",
      featureFlag: null,
    }),
  ],
);
