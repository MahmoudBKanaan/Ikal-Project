import type { ApiLocale, ApiSuccess } from "@shared/api/contracts/api-response";
import type { HttpTransportRequest } from "@shared/api/client/transport";

import {
  parseCurrentUserSession,
  parseLoginResponse,
  requireInternalLogin,
  type CurrentUserSession,
  type LoginResponse,
} from "./auth-contracts";

interface AuthTransport {
  request<T>(request: HttpTransportRequest<T>): Promise<ApiSuccess<T>>;
}

const json = (value: unknown): string => JSON.stringify(value);
const booleanResult =
  (field: string) =>
  (value: unknown): boolean => {
    if (
      typeof value !== "object" ||
      value === null ||
      (value as Record<string, unknown>)[field] !== true
    ) {
      throw new TypeError(`Expected ${field}=true`);
    }
    return true;
  };

export class AuthClient {
  constructor(
    private readonly transport: AuthTransport,
    private readonly locale: () => ApiLocale,
  ) {}

  async login(
    email: string,
    password: string,
    signal?: AbortSignal,
  ): Promise<LoginResponse> {
    const response = await this.post(
      "/api/v1/auth/login",
      "auth.login",
      { email, password },
      parseLoginResponse,
      signal,
    );
    return requireInternalLogin(response.data);
  }

  refresh(refreshToken: string, signal?: AbortSignal) {
    return this.post(
      "/api/v1/auth/refresh",
      "auth.refresh",
      { refreshToken },
      (value) => value,
      signal,
    );
  }

  logout(refreshToken: string, signal?: AbortSignal) {
    return this.post(
      "/api/v1/auth/logout",
      "auth.logout",
      { refreshToken },
      booleanResult("loggedOut"),
      signal,
    );
  }

  requestPasswordReset(email: string, signal?: AbortSignal) {
    return this.post(
      "/api/v1/auth/password-reset/request",
      "auth.password-reset.request",
      { email },
      booleanResult("accepted"),
      signal,
    );
  }

  confirmPasswordReset(
    token: string,
    newPassword: string,
    signal?: AbortSignal,
  ) {
    return this.post(
      "/api/v1/auth/password-reset/confirm",
      "auth.password-reset.confirm",
      { token, newPassword },
      booleanResult("confirmed"),
      signal,
    );
  }

  requestWhatsAppOtp(phone: string, signal?: AbortSignal) {
    return this.post(
      "/api/v1/auth/otp/whatsapp/request",
      "auth.whatsapp.request",
      { phone },
      (value) => value,
      signal,
    );
  }

  async verifyWhatsAppOtp(
    verificationId: string,
    otp: string,
    signal?: AbortSignal,
  ): Promise<LoginResponse> {
    const response = await this.post(
      "/api/v1/auth/otp/whatsapp/verify",
      "auth.whatsapp.verify",
      { verificationId, otp },
      parseLoginResponse,
      signal,
    );
    return requireInternalLogin(response.data);
  }

  loadSession(signal?: AbortSignal): Promise<ApiSuccess<CurrentUserSession>> {
    return this.transport.request({
      operationKey: "auth.session",
      path: "/api/v1/auth/session",
      locale: this.locale(),
      method: "GET",
      retryMode: "safe-read",
      parseData: parseCurrentUserSession,
      ...(signal === undefined ? {} : { signal }),
    });
  }

  private post<T>(
    path: `/${string}`,
    operationKey: string,
    body: unknown,
    parseData: (value: unknown) => T,
    signal?: AbortSignal,
  ): Promise<ApiSuccess<T>> {
    return this.transport.request({
      operationKey,
      path,
      locale: this.locale(),
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: json(body),
      retryMode: "none",
      parseData,
      ...(signal === undefined ? {} : { signal }),
    });
  }
}
