export type AppRoute =
  | "login"
  | "forgot-password"
  | "password-reset"
  | "otp"
  | "dashboard"
  | "brand-selector"
  | "legal-entity-selector"
  | "branch-selector"
  | "menu-list"
  | "menu-detail"
  | "item-editor"
  | "price-editor"
  | "modifier-editor"
  | "offers-editor"
  | "loyalty-settings"
  | "customer-list"
  | "customer-detail"
  | "blacklist"
  | "orders-board"
  | "order-detail"
  | "foundation"
  | "not-found";

export interface RouteDefinition {
  readonly id: AppRoute;
  readonly path: string;
  readonly public: boolean;
  readonly navigation: "auth-entry" | "application-entry";
  readonly lazy: true;
}

export const routeDefinitions: readonly RouteDefinition[] = Object.freeze([
  {
    id: "login",
    path: "/auth/login",
    public: true,
    navigation: "auth-entry",
    lazy: true,
  },
  {
    id: "forgot-password",
    path: "/auth/forgot-password",
    public: true,
    navigation: "auth-entry",
    lazy: true,
  },
  {
    id: "password-reset",
    path: "/auth/password-reset",
    public: true,
    navigation: "auth-entry",
    lazy: true,
  },
  {
    id: "otp",
    path: "/auth/otp",
    public: true,
    navigation: "auth-entry",
    lazy: true,
  },
  {
    id: "order-detail",
    path: "/orders/:orderId",
    public: false,
    navigation: "application-entry",
    lazy: true,
  },
  {
    id: "orders-board",
    path: "/orders",
    public: false,
    navigation: "application-entry",
    lazy: true,
  },
  {
    id: "blacklist",
    path: "/customers/blacklist",
    public: false,
    navigation: "application-entry",
    lazy: true,
  },
  {
    id: "customer-detail",
    path: "/customers/:customerId",
    public: false,
    navigation: "application-entry",
    lazy: true,
  },
  {
    id: "customer-list",
    path: "/customers",
    public: false,
    navigation: "application-entry",
    lazy: true,
  },
  {
    id: "loyalty-settings",
    path: "/loyalty",
    public: false,
    navigation: "application-entry",
    lazy: true,
  },
  {
    id: "offers-editor",
    path: "/offers",
    public: false,
    navigation: "application-entry",
    lazy: true,
  },
  {
    id: "modifier-editor",
    path: "/menu/modifiers",
    public: false,
    navigation: "application-entry",
    lazy: true,
  },
  {
    id: "price-editor",
    path: "/menu/items/:itemId/prices",
    public: false,
    navigation: "application-entry",
    lazy: true,
  },
  {
    id: "item-editor",
    path: "/menu/items/:itemId/edit",
    public: false,
    navigation: "application-entry",
    lazy: true,
  },
  {
    id: "menu-detail",
    path: "/menus/:menuId",
    public: false,
    navigation: "application-entry",
    lazy: true,
  },
  {
    id: "menu-list",
    path: "/menus",
    public: false,
    navigation: "application-entry",
    lazy: true,
  },
  {
    id: "branch-selector",
    path: "/scope/outlets",
    public: false,
    navigation: "application-entry",
    lazy: true,
  },
  {
    id: "legal-entity-selector",
    path: "/scope/legal-entities",
    public: false,
    navigation: "application-entry",
    lazy: true,
  },
  {
    id: "brand-selector",
    path: "/scope/brands",
    public: false,
    navigation: "application-entry",
    lazy: true,
  },
  {
    id: "dashboard",
    path: "/dashboard",
    public: false,
    navigation: "application-entry",
    lazy: true,
  },
  {
    id: "foundation",
    path: "/",
    public: false,
    navigation: "application-entry",
    lazy: true,
  },
]);

export function resolveRoute(pathname: string): AppRoute {
  const exact = routeDefinitions.find((route) => route.path === pathname)?.id;
  if (exact !== undefined) return exact;
  if (
    /^\/customers\/[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/iu.test(
      pathname,
    )
  ) {
    return "customer-detail";
  }
  if (
    /^\/orders\/[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/iu.test(
      pathname,
    )
  ) {
    return "order-detail";
  }
  if (
    /^\/menu\/items\/[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}\/prices$/iu.test(
      pathname,
    )
  ) {
    return "price-editor";
  }
  if (
    /^\/menu\/items\/[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}\/edit$/iu.test(
      pathname,
    )
  ) {
    return "item-editor";
  }
  return /^\/menus\/[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/iu.test(
    pathname,
  )
    ? "menu-detail"
    : "not-found";
}

export function customerIdFromPath(pathname: string): string | null {
  const match =
    /^\/customers\/([0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12})$/iu.exec(
      pathname,
    );
  return match?.[1] ?? null;
}

export function orderIdFromPath(pathname: string): string | null {
  const match =
    /^\/orders\/([0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12})$/iu.exec(
      pathname,
    );
  return match?.[1] ?? null;
}

export function isPublicRoute(route: AppRoute): boolean {
  return routeDefinitions.some(
    (definition) => definition.id === route && definition.public,
  );
}
