import {
  GeneratedScope,
  generatedScopeTypes,
  type GeneratedScopeType,
} from "./generated/catalogue";

export type ScopeType = GeneratedScopeType;

export const Scope = GeneratedScope;
export { generatedScopeTypes };

const knownTypes: ReadonlySet<string> = new Set(generatedScopeTypes);

const SCOPE_RESOURCE_ID =
  /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/iu;

export interface ScopeRecord {
  readonly type: ScopeType;
  readonly resourceId: string;
  readonly nameEn?: string;
  readonly nameAr?: string;
}

export function isScopeType(value: string): value is ScopeType {
  return knownTypes.has(value);
}

export function isScopeResourceId(value: string): boolean {
  return SCOPE_RESOURCE_ID.test(value);
}

export function scopeType<C extends ScopeType>(type: C): C {
  if (!isScopeType(type)) {
    throw new Error(`Unknown scope type (fail closed): ${String(type)}`);
  }
  return type;
}

export function parseScopeRecord(value: unknown): ScopeRecord {
  if (typeof value !== "object" || value === null || Array.isArray(value)) {
    throw new Error("Invalid scope record (fail closed)");
  }
  const record = value as Record<string, unknown>;
  const type = record["type"] ?? record["scopeType"];
  const resourceId = record["resourceId"] ?? record["scopeId"];
  if (typeof type !== "string" || !isScopeType(type)) {
    throw new Error(`Unknown scope type (fail closed): ${String(type)}`);
  }
  if (typeof resourceId !== "string" || !isScopeResourceId(resourceId)) {
    throw new Error(
      `Invalid scope resourceId (fail closed): ${String(resourceId)}`,
    );
  }
  const nameEn = optionalScopeName(record["nameEn"]);
  const nameAr = optionalScopeName(record["nameAr"]);
  return Object.freeze({
    type,
    resourceId,
    ...(nameEn === undefined ? {} : { nameEn }),
    ...(nameAr === undefined ? {} : { nameAr }),
  });
}

function optionalScopeName(value: unknown): string | undefined {
  if (value === undefined || value === null) return undefined;
  if (typeof value !== "string") {
    throw new Error("Invalid scope display name (fail closed)");
  }
  const normalized = value.trim();
  return normalized.length === 0 ? undefined : normalized;
}
