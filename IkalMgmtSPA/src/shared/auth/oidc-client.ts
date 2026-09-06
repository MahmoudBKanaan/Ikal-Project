import type { SessionTransportStrategy } from "@shared/api/client/session-strategy";
import {
  readUnknownJson,
  transportFetch,
} from "@shared/api/client/fetch-bridge";
import { safeReturnPath } from "./safe-return-path";
import { sha256 } from "./sha256";
import type { OidcRuntimeConfig } from "./runtime-config";
import { isLocalDevelopmentHost } from "@shared/config/local-development-host";

const transactionKey = "ikal.ifm.oidc.transaction";

interface AuthorizationTransaction {
  readonly state: string;
  readonly nonce: string;
  readonly verifier: string;
  readonly returnPath: string;
  readonly createdAt: number;
}

interface TokenSet {
  readonly accessToken: string;
  readonly refreshToken: string | null;
  readonly idToken: string | null;
  readonly expiresAt: number;
}

export type OidcCallbackResult =
  | { readonly kind: "authenticated"; readonly returnPath: string }
  | { readonly kind: "login-required" }
  | { readonly kind: "mfa-required" }
  | { readonly kind: "account-disabled" }
  | { readonly kind: "error" };

function base64Url(bytes: Uint8Array): string {
  let binary = "";
  bytes.forEach((byte) => (binary += String.fromCharCode(byte)));
  return btoa(binary)
    .replaceAll("+", "-")
    .replaceAll("/", "_")
    .replace(/=+$/u, "");
}

function randomValue(bytes = 32): string {
  return base64Url(crypto.getRandomValues(new Uint8Array(bytes)));
}

async function challenge(verifier: string): Promise<string> {
  const input = new TextEncoder().encode(verifier);
  const subtle = (crypto as unknown as { readonly subtle?: SubtleCrypto })
    .subtle;
  if (subtle !== undefined) {
    return base64Url(new Uint8Array(await subtle.digest("SHA-256", input)));
  }
  if (!isLocalDevelopmentHost(window.location.hostname)) {
    throw new Error(
      "Web Crypto is required outside local development networks",
    );
  }
  return base64Url(sha256(input));
}

function callbackUri(): string {
  return new URL("/auth/callback", window.location.origin).toString();
}

function hasValidIdTokenClaims(
  value: unknown,
  expected: Readonly<{ nonce: string; issuer: string; audience: string }>,
): boolean {
  if (typeof value !== "object" || value === null) return false;
  const idToken = (value as Record<string, unknown>)["id_token"];
  if (typeof idToken !== "string") return false;
  const payload = idToken.split(".")[1];
  if (!payload) return false;
  try {
    const base64 = payload.replaceAll("-", "+").replaceAll("_", "/");
    const claims = JSON.parse(
      atob(base64.padEnd(Math.ceil(base64.length / 4) * 4, "=")),
    ) as Record<string, unknown>;
    const audience = claims["aud"];
    const acceptedAudience =
      audience === expected.audience ||
      (Array.isArray(audience) && audience.includes(expected.audience));
    const expiresAt = claims["exp"];
    return (
      claims["nonce"] === expected.nonce &&
      claims["iss"] === expected.issuer &&
      acceptedAudience &&
      typeof expiresAt === "number" &&
      expiresAt * 1000 > Date.now()
    );
  } catch {
    return false;
  }
}

function readTransaction(): AuthorizationTransaction | null {
  const value = sessionStorage.getItem(transactionKey);
  if (value === null) return null;
  try {
    const parsed = JSON.parse(value) as AuthorizationTransaction;
    return Date.now() - parsed.createdAt <= 10 * 60_000 ? parsed : null;
  } catch {
    return null;
  }
}

export class OidcPkceClient {
  private tokens: TokenSet | null = null;
  private refreshInFlight: Promise<boolean> | null = null;

  constructor(
    readonly config: OidcRuntimeConfig,
    private readonly fetchImplementation?: typeof fetch,
    private readonly navigate: (url: URL) => void = (url) => {
      window.location.assign(url);
    },
  ) {}

  readonly sessionStrategy: SessionTransportStrategy = {
    credentials: "omit",
    canRefresh: true,
    authorize: async (headers) => {
      let tokens = this.tokens;
      if (tokens === null) return;
      if (tokens.expiresAt <= Date.now() + 15_000) {
        if (!(await this.refresh())) return;
        tokens = this.requireTokens();
      }
      headers.set("Authorization", `Bearer ${tokens.accessToken}`);
    },
    refresh: () => this.refresh(),
  };

  async beginAuthorization(
    returnPath = window.location.pathname,
    options: Readonly<{ prompt?: "none" }> = {},
  ): Promise<never> {
    const transaction: AuthorizationTransaction = {
      state: randomValue(),
      nonce: randomValue(),
      verifier: randomValue(64),
      returnPath: safeReturnPath(returnPath),
      createdAt: Date.now(),
    };
    sessionStorage.setItem(transactionKey, JSON.stringify(transaction));
    const authorization = new URL(this.config.authorizationEndpoint);
    authorization.search = new URLSearchParams({
      client_id: this.config.managementClientId,
      redirect_uri: callbackUri(),
      response_type: "code",
      scope: "openid profile email",
      state: transaction.state,
      nonce: transaction.nonce,
      code_challenge: await challenge(transaction.verifier),
      code_challenge_method: "S256",
      ...(options.prompt === undefined ? {} : { prompt: options.prompt }),
    }).toString();
    this.navigate(authorization);
    return new Promise<never>(() => undefined);
  }

  async handleCallback(
    url = new URL(window.location.href),
  ): Promise<OidcCallbackResult> {
    const transaction = readTransaction();
    sessionStorage.removeItem(transactionKey);
    const error = url.searchParams.get("error");
    const description =
      url.searchParams.get("error_description")?.toLowerCase() ?? "";
    if (error !== null) {
      if (error === "login_required") return { kind: "login-required" };
      if (description.includes("mfa") || error === "interaction_required")
        return { kind: "mfa-required" };
      if (description.includes("disabled")) return { kind: "account-disabled" };
      return { kind: "error" };
    }
    const code = url.searchParams.get("code");
    const state = url.searchParams.get("state");
    if (transaction === null || code === null || state !== transaction.state)
      return { kind: "error" };
    const response = await transportFetch(
      this.fetchImplementation,
      this.config.tokenEndpoint,
      {
        method: "POST",
        credentials: "omit",
        headers: { "Content-Type": "application/x-www-form-urlencoded" },
        body: new URLSearchParams({
          grant_type: "authorization_code",
          client_id: this.config.managementClientId,
          redirect_uri: callbackUri(),
          code,
          code_verifier: transaction.verifier,
        }),
      },
    );
    if (!response.ok) return { kind: "error" };
    const tokenResponse = await readUnknownJson(response);
    if (
      !hasValidIdTokenClaims(tokenResponse, {
        nonce: transaction.nonce,
        issuer: this.config.issuer,
        audience: this.config.managementClientId,
      })
    ) {
      return { kind: "error" };
    }
    this.acceptTokens(tokenResponse);
    return { kind: "authenticated", returnPath: transaction.returnPath };
  }

  refresh(): Promise<boolean> {
    this.refreshInFlight ??= this.performRefresh().finally(() => {
      this.refreshInFlight = null;
    });
    return this.refreshInFlight;
  }

  clear(): void {
    this.tokens = null;
    sessionStorage.removeItem(transactionKey);
  }

  endSessionUrl(): string {
    const endpoint = new URL(this.config.endSessionEndpoint);
    endpoint.searchParams.set("client_id", this.config.managementClientId);
    endpoint.searchParams.set(
      "post_logout_redirect_uri",
      new URL("/auth/login", window.location.origin).toString(),
    );
    if (this.tokens?.idToken)
      endpoint.searchParams.set("id_token_hint", this.tokens.idToken);
    return endpoint.toString();
  }

  private async performRefresh(): Promise<boolean> {
    const refreshToken = this.tokens?.refreshToken;
    if (!refreshToken) {
      return this.failRecovery();
    }
    try {
      const response = await transportFetch(
        this.fetchImplementation,
        this.config.tokenEndpoint,
        {
          method: "POST",
          credentials: "omit",
          headers: { "Content-Type": "application/x-www-form-urlencoded" },
          body: new URLSearchParams({
            grant_type: "refresh_token",
            client_id: this.config.managementClientId,
            refresh_token: refreshToken,
          }),
        },
      );
      if (!response.ok) return this.failRecovery();
      this.acceptTokens(await readUnknownJson(response), refreshToken);
      return true;
    } catch {
      return this.failRecovery();
    }
  }

  private requireTokens(): TokenSet {
    if (this.tokens === null) {
      throw new Error("OIDC refresh succeeded without a token set");
    }
    return this.tokens;
  }

  private failRecovery(): false {
    this.clear();
    window.dispatchEvent(new Event("ikal:session-expired"));
    return false;
  }

  private acceptTokens(
    value: unknown,
    fallbackRefreshToken: string | null = null,
  ): void {
    if (typeof value !== "object" || value === null)
      throw new TypeError("Invalid token response");
    const token = value as Record<string, unknown>;
    if (typeof token["access_token"] !== "string")
      throw new TypeError("Missing access token");
    const expiresIn =
      typeof token["expires_in"] === "number" ? token["expires_in"] : 60;
    this.tokens = {
      accessToken: token["access_token"],
      refreshToken:
        typeof token["refresh_token"] === "string"
          ? token["refresh_token"]
          : fallbackRefreshToken,
      idToken: typeof token["id_token"] === "string" ? token["id_token"] : null,
      expiresAt: Date.now() + Math.max(1, expiresIn) * 1000,
    };
  }
}
