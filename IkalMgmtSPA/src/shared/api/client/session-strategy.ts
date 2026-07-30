export interface SessionTransportStrategy {
  readonly credentials: RequestCredentials;
  readonly canRefresh: boolean;
  authorize(headers: Headers): Promise<void>;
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
