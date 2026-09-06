import type { ApiLocale, ApiSuccess } from "@shared/api/contracts/api-response";
import type { HttpTransportRequest } from "@shared/api/client/transport";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";

import {
  parseCurrentUserSession,
  type CurrentUserSession,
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

  login(email: string, password: string) {
    return this.post(
      generatedOperationPath("login"),
      "auth.login",
      { email, password },
      (value) => {
        const result = value as {
          mfaRequired?: boolean;
          passwordResetRequired?: boolean;
        };
        if (result.mfaRequired || result.passwordResetRequired)
          throw new Error("Additional authentication is required");
        return value;
      },
    );
  }

  revokeSession(signal?: AbortSignal) {
    return this.post(
      generatedOperationPath("revokeAll"),
      "auth.session.revoke-all",
      {},
      (value) => value,
      signal,
    );
  }

  requestPasswordReset(email: string, signal?: AbortSignal) {
    return this.post(
      generatedOperationPath("request"),
      "auth.password-reset.request",
      { email },
      booleanResult("accepted"),
      signal,
    );
  }

  confirmPasswordReset(
    email: string,
    token: string,
    newPassword: string,
    signal?: AbortSignal,
  ) {
    return this.post(
      generatedOperationPath("confirm"),
      "auth.password-reset.confirm",
      { email, token, newPassword },
      booleanResult("confirmed"),
      signal,
    );
  }

  loadSession(signal?: AbortSignal): Promise<ApiSuccess<CurrentUserSession>> {
    return this.transport.request({
      operationKey: "auth.session",
      path: generatedOperationPath("current"),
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
