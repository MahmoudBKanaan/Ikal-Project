import {
  GeneratedPermission,
  generatedPermissionCodes,
  type GeneratedPermissionCode,
} from "./generated/catalogue";

export type PermissionCode = GeneratedPermissionCode;

export const Permission = GeneratedPermission;

const knownCodes: ReadonlySet<string> = new Set(generatedPermissionCodes);

export function isPermissionCode(value: string): value is PermissionCode {
  return knownCodes.has(value);
}

export function permission<C extends PermissionCode>(code: C): C {
  if (!isPermissionCode(code)) {
    throw new Error(`Unknown permission code (fail closed): ${String(code)}`);
  }
  return code;
}

export function permissions<const C extends readonly PermissionCode[]>(
  ...codes: C
): C {
  for (const code of codes) {
    permission(code);
  }
  return codes;
}

export function knownPermissionCodes(
  values: readonly string[],
): readonly PermissionCode[] {
  const codes: PermissionCode[] = [];
  for (const value of values) {
    const trimmed = value.trim();
    if (isPermissionCode(trimmed)) codes.push(trimmed);
  }
  return Object.freeze(codes);
}
