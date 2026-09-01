export interface ManagedKitchen {
  readonly id: string;
  readonly companyId: string;
  readonly outletId: string;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly routingKey: string;
  readonly kitchenType: string;
  readonly capacityLevel: number | null;
  readonly status: "ACTIVE" | "INACTIVE";
  readonly version: number;
}

export interface KitchenStation {
  readonly id: string;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly sortOrder: number;
  readonly status: string;
}

export type KitchensManagementState =
  | { readonly kind: "loading" }
  | { readonly kind: "empty" }
  | { readonly kind: "filtered-empty" }
  | { readonly kind: "permission-limited" }
  | { readonly kind: "validation" }
  | { readonly kind: "conflict" }
  | { readonly kind: "rate-limited" }
  | { readonly kind: "integration-error" }
  | { readonly kind: "offline" }
  | { readonly kind: "disabled" }
  | { readonly kind: "submitting" }
  | { readonly kind: "not-found" }
  | { readonly kind: "success"; readonly kitchens: readonly ManagedKitchen[] };

export type KitchenEditState =
  | Exclude<KitchensManagementState, { readonly kind: "success" }>
  | { readonly kind: "success"; readonly kitchen: ManagedKitchen };

function record(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

export function adaptManagedKitchen(value: unknown): ManagedKitchen {
  if (!record(value)) throw new TypeError("Invalid kitchen");
  return Object.freeze({
    id: toText(value["id"]),
    companyId: toText(value["ikalCompanyId"]),
    outletId: toText(value["outletId"]),
    nameEn: toText(value["nameEn"]),
    nameAr: toText(value["nameAr"]),
    routingKey: toText(value["routingKey"], "GENERAL"),
    kitchenType: toText(value["kitchenType"], "BRAND_KITCHEN"),
    capacityLevel:
      typeof value["capacityLevel"] === "number"
        ? value["capacityLevel"]
        : null,
    status: value["status"] === "INACTIVE" ? "INACTIVE" : "ACTIVE",
    version: typeof value["version"] === "number" ? value["version"] : 0,
  });
}

export function adaptKitchenStation(value: unknown): KitchenStation {
  if (!record(value)) throw new TypeError("Invalid station");
  return Object.freeze({
    id: toText(value["id"]),
    nameEn: toText(value["nameEn"]),
    nameAr: toText(value["nameAr"]),
    sortOrder: typeof value["sortOrder"] === "number" ? value["sortOrder"] : 0,
    status: toText(value["status"], "ACTIVE"),
  });
}
import { toText } from "@shared/api/adapters/value-coercion";
