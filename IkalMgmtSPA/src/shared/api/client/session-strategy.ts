export interface SessionTransportStrategy {
  readonly credentials: RequestCredentials;
  readonly canRefresh: boolean;
  authorize(headers: Headers, method: string): Promise<void>;
  refresh(): Promise<boolean>;
}

export const anonymousSessionStrategy: SessionTransportStrategy = Object.freeze(
  {
    credentials: "omit",
    canRefresh: false,
    authorize: async () => Promise.resolve(),
    refresh: async () => Promise.resolve(false),
  },
);

let activeBrowserSessionStrategy: SessionTransportStrategy =
  anonymousSessionStrategy;

/** Shared indirection used by generated/domain clients after runtime OIDC discovery. */
export const browserSessionStrategy: SessionTransportStrategy = {
  get credentials() {
    return activeBrowserSessionStrategy.credentials;
  },
  get canRefresh() {
    return activeBrowserSessionStrategy.canRefresh;
  },
  authorize: (headers, method) =>
    activeBrowserSessionStrategy.authorize(headers, method),
  refresh: () => activeBrowserSessionStrategy.refresh(),
};

export function configureBrowserSessionStrategy(
  strategy: SessionTransportStrategy,
): void {
  activeBrowserSessionStrategy = strategy;
}
