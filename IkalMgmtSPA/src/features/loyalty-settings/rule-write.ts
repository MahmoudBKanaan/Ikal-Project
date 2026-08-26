import type { CurrentScope } from "@shared/scope/current-scope";
import { Scope } from "@shared/scope/scope-catalogue";
import type { RuleWrite } from "./api";

const value = (data: FormData, name: string) => {
  const entry = data.get(name);
  return typeof entry === "string" ? entry.trim() : "";
};
const iso = (data: FormData, name: string) => {
  const entry = value(data, name);
  return entry === "" ? undefined : new Date(entry).toISOString();
};

export function buildRuleBody(d: FormData, scope: CurrentScope): RuleWrite {
  const type = value(d, "ruleType"),
    scopeId = scope.salesChannel?.id ?? scope.brand?.id,
    scopeType = scope.salesChannel
      ? Scope.SalesChannel
      : scope.brand
        ? Scope.Brand
        : Scope.IkalCompany;
  const validFrom = iso(d, "validFrom");
  if (validFrom === undefined) throw new Error("A valid-from date is required");
  return {
    code: value(d, "code").toUpperCase(),
    nameEn: value(d, "nameEn"),
    nameAr: value(d, "nameAr"),
    ruleType: type,
    scopeType,
    validFrom,
    ...(scopeId ? { scopeId } : {}),
    ...(scope.brand?.id ? { brandId: scope.brand.id } : {}),
    ...(scope.salesChannel?.id
      ? { salesChannelId: scope.salesChannel.id }
      : {}),
    ...(iso(d, "validTo") ? { validTo: iso(d, "validTo") } : {}),
    ...(type === "EARN" ? { pointsPerSar: value(d, "pointsPerSar") } : {}),
    ...(type === "REDEEM"
      ? {
          sarPerPoint: value(d, "sarPerPoint"),
          minimumPoints: Number(value(d, "minimumPoints") || 0),
        }
      : {}),
    ...(type === "EXPIRY"
      ? { expiryDays: Number(value(d, "expiryDays")) }
      : {}),
  } as RuleWrite;
}
