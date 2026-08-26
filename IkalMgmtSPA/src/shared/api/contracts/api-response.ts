export type ApiLocale = "ar" | "en";
export type ApiDirection = "RTL" | "LTR";

export interface FieldErrorDetail {
  readonly field: string;
  readonly code: string;
  readonly message: string;
  readonly rejectedValue: unknown;
}

export interface ApiError {
  readonly code: string;
  readonly message: string;
  readonly messageAr: string | null;
  readonly details: readonly string[];
  readonly fieldErrors: readonly FieldErrorDetail[];
}

export interface ApiMeta {
  readonly requestId: string;
  readonly timestamp: string;
  readonly locale: ApiLocale;
  readonly direction: ApiDirection;
}

export interface ApiSuccess<T> {
  readonly success: true;
  readonly data: T;
  readonly error: null;
  readonly meta: ApiMeta;
}

export interface ApiFailure {
  readonly success: false;
  readonly data: null;
  readonly error: ApiError;
  readonly meta: ApiMeta;
}

export type ApiResponse<T> = ApiSuccess<T> | ApiFailure;

export class ApiContractError extends Error {
  override readonly name = "ApiContractError";
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

function requireRecord(value: unknown, path: string): Record<string, unknown> {
  if (!isRecord(value)) throw new ApiContractError(`${path} must be an object`);
  return value;
}

function requireString(value: unknown, path: string): string {
  if (typeof value !== "string" || value.length === 0) {
    throw new ApiContractError(`${path} must be a non-empty string`);
  }
  return value;
}

function nullableString(value: unknown, path: string): string | null {
  if (value === null) return null;
  return requireString(value, path);
}

function stringArray(value: unknown, path: string): readonly string[] {
  if (!Array.isArray(value)) {
    throw new ApiContractError(`${path} must be a string array`);
  }
  const entries = value as unknown[];
  if (entries.some((entry) => typeof entry !== "string")) {
    throw new ApiContractError(`${path} must be a string array`);
  }
  return Object.freeze(entries as string[]);
}

function parseLocale(value: unknown): ApiLocale {
  const locale = requireString(value, "meta.locale")
    .trim()
    .toLowerCase()
    .replaceAll("_", "-");
  const language = locale.split("-", 1)[0];

  if (language !== "ar" && language !== "en") {
    throw new ApiContractError("meta.locale must use the ar or en language");
  }
  return language;
}

function parseMeta(value: unknown): ApiMeta {
  const meta = requireRecord(value, "meta");
  const locale = parseLocale(meta["locale"]);
  const direction = requireString(meta["direction"], "meta.direction");
  const timestamp = requireString(meta["timestamp"], "meta.timestamp");

  if (direction !== "RTL" && direction !== "LTR") {
    throw new ApiContractError("meta.direction must be RTL or LTR");
  }
  if (Number.isNaN(Date.parse(timestamp))) {
    throw new ApiContractError("meta.timestamp must be an ISO timestamp");
  }

  return Object.freeze({
    requestId: requireString(meta["requestId"], "meta.requestId"),
    timestamp,
    locale,
    direction,
  });
}

function parseFieldErrors(value: unknown): readonly FieldErrorDetail[] {
  if (!Array.isArray(value)) {
    throw new ApiContractError("error.fieldErrors must be an array");
  }
  const entries = value as unknown[];
  return Object.freeze(
    entries.map((entry, index) => {
      const itemPath = `error.fieldErrors[${String(index)}]`;
      const fieldError = requireRecord(entry, itemPath);
      return Object.freeze({
        field: requireString(fieldError["field"], `${itemPath}.field`),
        code: requireString(fieldError["code"], `${itemPath}.code`),
        message: requireString(fieldError["message"], `${itemPath}.message`),
        rejectedValue: fieldError["rejectedValue"],
      });
    }),
  );
}

function parseError(value: unknown): ApiError {
  const error = requireRecord(value, "error");
  return Object.freeze({
    code: requireString(error["code"], "error.code"),
    message: requireString(error["message"], "error.message"),
    messageAr: nullableString(error["messageAr"], "error.messageAr"),
    details: stringArray(error["details"], "error.details"),
    fieldErrors: parseFieldErrors(error["fieldErrors"]),
  });
}

export function parseApiResponse<T>(
  value: unknown,
  parseData: (data: unknown) => T,
): ApiResponse<T> {
  const response = requireRecord(value, "response");
  const meta = parseMeta(response["meta"]);

  if (response["success"] === true) {
    if (response["error"] !== null) {
      throw new ApiContractError("successful response.error must be null");
    }
    return Object.freeze({
      success: true,
      data: parseData(response["data"]),
      error: null,
      meta,
    });
  }

  if (response["success"] === false) {
    if (response["data"] !== null) {
      throw new ApiContractError("failed response.data must be null");
    }
    return Object.freeze({
      success: false,
      data: null,
      error: parseError(response["error"]),
      meta,
    });
  }

  throw new ApiContractError("response.success must be boolean");
}
