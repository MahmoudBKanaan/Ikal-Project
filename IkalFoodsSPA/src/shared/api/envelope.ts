import { defaultLocale } from '@shared/i18n/locale';
import { readBackendLocaleMetadata } from '@shared/i18n/locale-metadata';

import { readSafeRequestId } from './request-ids';

import type { SupportedLocale, TextDirection } from '@shared/i18n/locale';

export type NormalizedFieldError = Readonly<{
  field: string;
  code: string;
  message: string;
  rejectedValue: unknown;
}>;

export type NormalizedApiError = Readonly<{
  code: string;
  message: string;
  messageAr: string | null;
  details: readonly string[];
  fieldErrors: readonly NormalizedFieldError[];
}>;

export type NormalizedApiMeta = Readonly<{
  requestId: string | undefined;
  timestamp: string | undefined;
  locale: SupportedLocale;
  direction: TextDirection;
}>;

export type NormalizedSuccessEnvelope<T> = Readonly<{
  success: true;
  data: T;
  error: null;
  meta: NormalizedApiMeta;
}>;

export type NormalizedFailureEnvelope = Readonly<{
  success: false;
  data: null;
  error: NormalizedApiError;
  meta: NormalizedApiMeta;
}>;

export type NormalizedEnvelope<T> = NormalizedSuccessEnvelope<T> | NormalizedFailureEnvelope;

export class ApiEnvelopeError extends Error {
  override readonly name = 'ApiEnvelopeError';
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function asString(value: unknown): string | undefined {
  return typeof value === 'string' && value.trim().length > 0 ? value : undefined;
}

function parseFieldErrors(value: unknown): readonly NormalizedFieldError[] {
  if (!Array.isArray(value)) return Object.freeze([]);

  const fieldErrors: NormalizedFieldError[] = [];
  for (const entry of value) {
    if (!isRecord(entry)) continue;
    const field = asString(entry.field);
    const code = asString(entry.code);
    const message = asString(entry.message);
    if (!field || !code || !message) continue;
    fieldErrors.push(
      Object.freeze({
        field,
        code,
        message,
        rejectedValue: entry.rejectedValue,
      }),
    );
  }
  return Object.freeze(fieldErrors);
}

function parseDetails(value: unknown): readonly string[] {
  if (!Array.isArray(value)) return Object.freeze([]);
  return Object.freeze(value.filter((entry): entry is string => typeof entry === 'string'));
}

function parseError(value: unknown): NormalizedApiError | null {
  if (!isRecord(value)) return null;
  const code = asString(value.code);
  const message = asString(value.message);
  if (!code || !message) return null;

  const messageAr = asString(value.messageAr) ?? null;
  return Object.freeze({
    code,
    message,
    messageAr,
    details: parseDetails(value.details),
    fieldErrors: parseFieldErrors(value.fieldErrors),
  });
}

function parseMeta(
  value: unknown,
  requestedLocale: SupportedLocale,
  headerRequestId?: string,
): NormalizedApiMeta {
  const localeMetadata = readBackendLocaleMetadata(
    isRecord(value) ? { meta: value } : undefined,
    requestedLocale,
  );
  const record = isRecord(value) ? value : null;
  const timestamp = asString(record?.timestamp);
  const requestId = readSafeRequestId(record?.requestId, headerRequestId);

  return Object.freeze({
    requestId,
    timestamp: timestamp && !Number.isNaN(Date.parse(timestamp)) ? timestamp : undefined,
    locale: localeMetadata.locale,
    direction: localeMetadata.direction,
  });
}

/**
 * Normalizes backend success/failure envelopes into a stable frontend shape.
 * Tolerates optional OpenAPI fields while rejecting bodies that cannot be treated
 * as the shared `{ success, data, error, meta }` contract.
 */
export function normalizeApiEnvelope<T>(
  value: unknown,
  parseData: (data: unknown) => T,
  options: Readonly<{
    requestedLocale?: SupportedLocale;
    headerRequestId?: string;
  }> = {},
): NormalizedEnvelope<T> {
  const requestedLocale = options.requestedLocale ?? defaultLocale;

  if (!isRecord(value) || typeof value.success !== 'boolean') {
    throw new ApiEnvelopeError('Response is not a public API envelope.');
  }

  const meta = parseMeta(value.meta, requestedLocale, options.headerRequestId);

  if (value.success) {
    if (value.error !== null && value.error !== undefined) {
      throw new ApiEnvelopeError('Successful envelope must set error to null.');
    }
    return Object.freeze({
      success: true,
      data: parseData(value.data),
      error: null,
      meta,
    });
  }

  const error = parseError(value.error);
  if (!error) {
    throw new ApiEnvelopeError('Failed envelope is missing a stable error payload.');
  }
  if (value.data !== null && value.data !== undefined) {
    throw new ApiEnvelopeError('Failed envelope must set data to null.');
  }

  return Object.freeze({
    success: false,
    data: null,
    error,
    meta,
  });
}

