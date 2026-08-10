import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { StorageLocationsPage } from "./StorageLocationsPage";
import {
  inactiveStorageLocations,
  mayAccessStorageLocations,
  storageLocationPermissionContract,
  storageLocationsCapabilityBoundary,
  storageLocationsDisplayPolicy,
  storageLocationsPrivacyPolicy,
  storageLocationsQueryKey,
} from "./model";
import type { StorageLocationsState } from "./model";

const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "scope-outlet-42", label: "Outlet" },
  kitchen: { id: "scope-kitchen-42", label: "Kitchen" },
} as const;

describe("Storage Locations post-MVP gate", () => {
  it("does not invent permissions or persistence entities", () => {
    expect(storageLocationPermissionContract).toBeNull();
    expect(mayAccessStorageLocations(new Set(["inventory.admin"]))).toBe(false);
    expect(inactiveStorageLocations()).toEqual({
      locations: [],
      contractStatus: "inactive",
    });
    expect(storageLocationsPrivacyPolicy).toEqual({
      persist: false,
      urlPayloads: false,
      logPayloads: false,
      analyticsPayloads: false,
      screenshotsContainBusinessData: false,
      fixturesContainBusinessData: false,
      clearOnScopeChange: true,
    });
    expect(storageLocationsDisplayPolicy).toEqual({
      directionSource: "locale-and-backend-meta",
      bidiIsolation: true,
      timeZone: "Asia/Riyadh",
      timeSource: "backend-instants-only",
      moneySource: "backend-exact-values-only",
      clientCalculations: false,
    });
    expect(storageLocationsCapabilityBoundary.allowedAfterActivation).toEqual([
      "location-administration",
    ]);
    expect(storageLocationsCapabilityBoundary.separatelyGated).toContain(
      "stock-balances",
    );
    expect(storageLocationsCapabilityBoundary.separatelyGated).toContain(
      "valuation",
    );
  });

  it("keys future reads by every scope dimension", () => {
    expect(storageLocationsQueryKey(scope)).toEqual([
      "inventory",
      "storage-locations",
      "company",
      "legal",
      "brand",
      "scope-outlet-42",
      "scope-kitchen-42",
    ]);
  });

  it("renders bilingual metadata and the contract gate", () => {
    const { rerender } = render(
      <StorageLocationsPage locale="en" scope={scope} />,
    );
    expect(
      screen.getByRole("heading", { name: "Storage Locations" }),
    ).toBeVisible();
    expect(
      screen.getByText("Storage Locations is deferred until after MVP"),
    ).toBeVisible();
    rerender(<StorageLocationsPage locale="ar" scope={scope} />);
    expect(
      screen.getByRole("heading", { name: "مواقع التخزين" }),
    ).toBeVisible();
    expect(screen.getByText("ما بعد الإطلاق الأولي")).toBeVisible();
  });

  it.each([
    ["loading", "Checking the contract", "status", "true"],
    ["empty", "No storage locations", "status", null],
    ["filtered-empty", "No matching locations", "status", null],
    ["permission-limited", "Access is unavailable", "status", null],
    ["not-found", "Page unavailable", "alert", null],
    ["validation", "The request could not be validated", "alert", null],
    ["conflict", "The server data has changed", "alert", null],
    ["rate-limited", "Too many requests", "alert", null],
    ["integration-error", "The service is unavailable", "alert", null],
    ["offline", "You are offline", "alert", null],
    ["disabled", "The module is disabled", "status", null],
    ["submitting", "Submitting request", "status", "true"],
    ["success", "The module is not activated", "status", null],
  ] as const)("renders %s safely", (kind, message, role, busy) => {
    const state: StorageLocationsState =
      kind === "success"
        ? { kind, data: inactiveStorageLocations() }
        : { kind };
    render(<StorageLocationsPage locale="en" scope={scope} state={state} />);
    const region = screen.getByRole(role);
    expect(region).toHaveTextContent(message);
    if (busy) expect(region).toHaveAttribute("aria-busy", busy);
  });

  it("does not render scope IDs or operational controls", () => {
    const { container } = render(
      <StorageLocationsPage locale="en" scope={scope} />,
    );
    expect(container).not.toHaveTextContent("company");
    expect(container).not.toHaveTextContent("scope-outlet-42");
    expect(container.querySelector("button")).toBeNull();
    expect(container.querySelector("a")).toBeNull();
    expect(container.querySelector(".storage-locations-layout")).not.toBeNull();
  });
});
