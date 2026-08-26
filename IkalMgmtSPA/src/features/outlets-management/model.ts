export interface ManagedOutlet {
  readonly id: string;
  readonly companyId: string;
  readonly legalEntityId: string | null;
  readonly brandId: string;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly outletType: string;
  readonly city: string | null;
  readonly cityId: string | null;
  readonly neighborhoodId: string | null;
  readonly addressEn: string | null;
  readonly addressAr: string | null;
  readonly latitude: string | null;
  readonly longitude: string | null;
  readonly status: "ACTIVE" | "INACTIVE";
  readonly defaultOutlet: boolean;
  readonly version: number;
}

export type OutletsManagementState =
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
  | { readonly kind: "success"; readonly outlets: readonly ManagedOutlet[] };

function record(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

export function adaptManagedOutlet(value: unknown): ManagedOutlet {
  if (!record(value)) throw new TypeError("Invalid outlet");
  return Object.freeze({
    id: String(value["id"] ?? ""),
    companyId: String(value["ikalCompanyId"] ?? ""),
    legalEntityId:
      typeof value["legalEntityId"] === "string"
        ? value["legalEntityId"]
        : null,
    brandId: String(value["brandId"] ?? ""),
    nameEn: String(value["nameEn"] ?? ""),
    nameAr: String(value["nameAr"] ?? ""),
    outletType: String(value["outletType"] ?? "PHYSICAL_BRANCH"),
    city: typeof value["city"] === "string" ? value["city"] : null,
    cityId: typeof value["cityId"] === "string" ? value["cityId"] : null,
    neighborhoodId: typeof value["neighborhoodId"] === "string" ? value["neighborhoodId"] : null,
    addressEn:
      typeof value["addressEn"] === "string" ? value["addressEn"] : null,
    addressAr:
      typeof value["addressAr"] === "string" ? value["addressAr"] : null,
    latitude: value["latitude"] == null ? null : String(value["latitude"]),
    longitude: value["longitude"] == null ? null : String(value["longitude"]),
    status: value["status"] === "INACTIVE" ? "INACTIVE" : "ACTIVE",
    defaultOutlet: value["defaultOutlet"] === true,
    version: typeof value["version"] === "number" ? value["version"] : 0,
  });
}

export interface OutletHours {
  readonly weekly: readonly {
    readonly dayOfWeek: string;
    readonly closed: boolean;
    readonly openTime: string | null;
    readonly closeTime: string | null;
  }[];
  readonly exceptions: readonly {
    readonly exceptionDate: string;
    readonly closed: boolean;
    readonly openTime: string | null;
    readonly closeTime: string | null;
    readonly reason: string | null;
  }[];
}

export interface OutletServiceArea {
  readonly id: string;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly city: string | null;
  readonly cityId: string | null;
  readonly neighborhoodId: string | null;
  readonly areaType: "CITY" | "RADIUS" | "POLYGON";
  readonly radiusKm: string | null;
  readonly centerLatitude: string | null;
  readonly centerLongitude: string | null;
  readonly geoJson: string | null;
  readonly deliveryFee: string;
  readonly minimumOrderAmount: string;
  readonly pickupEnabled: boolean;
  readonly deliveryEnabled: boolean;
  readonly status: string;
}

export function adaptOutletHours(value: unknown): OutletHours {
  if (!record(value)) throw new TypeError("Invalid hours");
  return Object.freeze({
    weekly: Array.isArray(value["weekly"])
      ? value["weekly"].filter(record).map((row) =>
          Object.freeze({
            dayOfWeek: String(row["dayOfWeek"] ?? ""),
            closed: row["closed"] === true,
            openTime:
              typeof row["openTime"] === "string" ? row["openTime"] : null,
            closeTime:
              typeof row["closeTime"] === "string" ? row["closeTime"] : null,
          }),
        )
      : [],
    exceptions: Array.isArray(value["exceptions"])
      ? value["exceptions"].filter(record).map((row) =>
          Object.freeze({
            exceptionDate: String(row["exceptionDate"] ?? ""),
            closed: row["closed"] === true,
            openTime:
              typeof row["openTime"] === "string" ? row["openTime"] : null,
            closeTime:
              typeof row["closeTime"] === "string" ? row["closeTime"] : null,
            reason: typeof row["reason"] === "string" ? row["reason"] : null,
          }),
        )
      : [],
  });
}

export function adaptServiceArea(value: unknown): OutletServiceArea {
  if (!record(value)) throw new TypeError("Invalid service area");
  return Object.freeze({
    id: String(value["id"] ?? ""),
    nameEn: String(value["nameEn"] ?? ""),
    nameAr: String(value["nameAr"] ?? ""),
    city: typeof value["city"] === "string" ? value["city"] : null,
    cityId: typeof value["cityId"] === "string" ? value["cityId"] : null,
    neighborhoodId: typeof value["neighborhoodId"] === "string" ? value["neighborhoodId"] : null,
    areaType: value["areaType"] === "RADIUS" || value["areaType"] === "POLYGON" ? value["areaType"] : "CITY",
    radiusKm: value["radiusKm"] == null ? null : String(value["radiusKm"]),
    centerLatitude: value["centerLatitude"] == null ? null : String(value["centerLatitude"]),
    centerLongitude: value["centerLongitude"] == null ? null : String(value["centerLongitude"]),
    geoJson: typeof value["geoJson"] === "string" ? value["geoJson"] : null,
    deliveryFee: String(value["deliveryFee"] ?? "0.00"),
    minimumOrderAmount: String(value["minimumOrderAmount"] ?? "0.00"),
    pickupEnabled: value["pickupEnabled"] !== false,
    deliveryEnabled: value["deliveryEnabled"] !== false,
    status: String(value["status"] ?? "ACTIVE"),
  });
}
