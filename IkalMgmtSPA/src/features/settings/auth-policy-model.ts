const forbiddenKey = /(?:secret|token|credential|password|private.?key)/iu;

export interface AuthenticationPolicyViewModel {
  readonly environment: string;
  readonly issuer: string;
  readonly mfaRequired: boolean;
  readonly mfaDisabledReason: string | null;
  readonly identityProvider: string;
  readonly productionHardeningRequired: boolean;
}

export interface IdentityProviderHealthViewModel {
  readonly status: "UP" | "DEGRADED" | "DOWN";
  readonly provider: string;
  readonly mfaRequired: boolean;
  readonly mfaDisabledReason: string | null;
  readonly checkedAt: string | null;
}

function record(value: unknown, label: string): Record<string, unknown> {
  if (typeof value !== "object" || value === null || Array.isArray(value))
    throw new TypeError(`${label} must be an object`);
  const result = value as Record<string, unknown>;
  if (
    Object.keys(result).some(
      (key) => key !== "secretsExposed" && forbiddenKey.test(key),
    )
  )
    throw new TypeError(`${label} contains a forbidden sensitive field`);
  return result;
}

function text(value: unknown, label: string): string {
  if (typeof value !== "string" || value.trim() === "")
    throw new TypeError(`${label} must be text`);
  return value;
}

function booleanValue(value: unknown, label: string): boolean {
  if (typeof value !== "boolean")
    throw new TypeError(`${label} must be boolean`);
  return value;
}

function optionalText(value: unknown, label: string): string | null {
  return value === null || value === undefined ? null : text(value, label);
}

export function adaptAuthenticationPolicy(
  value: unknown,
): AuthenticationPolicyViewModel {
  const source = record(value, "authentication policy");
  return Object.freeze({
    environment: text(source["environment"], "environment"),
    issuer: text(source["issuer"], "issuer"),
    mfaRequired: booleanValue(source["mfaRequired"], "mfaRequired"),
    mfaDisabledReason: optionalText(
      source["mfaDisabledReason"],
      "mfaDisabledReason",
    ),
    identityProvider: text(source["identityProvider"], "identityProvider"),
    productionHardeningRequired: booleanValue(
      source["productionHardeningRequired"],
      "productionHardeningRequired",
    ),
  });
}

export function adaptIdentityProviderHealth(
  value: unknown,
): IdentityProviderHealthViewModel {
  const source = record(value, "identity health");
  if (source["secretsExposed"] !== false)
    throw new TypeError("identity health must attest that secrets are hidden");
  const status = text(source["status"], "status");
  if (status !== "UP" && status !== "DEGRADED" && status !== "DOWN")
    throw new TypeError("identity health status is invalid");
  return Object.freeze({
    status,
    provider: text(source["provider"], "provider"),
    mfaRequired: booleanValue(source["mfaRequired"], "mfaRequired"),
    mfaDisabledReason: optionalText(
      source["mfaDisabledReason"],
      "mfaDisabledReason",
    ),
    checkedAt: optionalText(source["checkedAt"], "checkedAt"),
  });
}
