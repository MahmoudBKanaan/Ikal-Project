import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { OutletsManagementPage } from "./OutletsManagementPage";
import { adaptManagedOutlet, adaptServiceArea } from "./model";
import { outletGoogleMapsUrl } from "./outlet-map-url";

const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: null,
  brand: { id: "brand", label: "Luqma" },
  outlet: null,
  kitchen: null,
} as const;

describe("Outlet management", () => {
  it("retains canonical coverage and money rules from the server", () => {
    const area = adaptServiceArea({
      id: "area-1",
      nameEn: "Center",
      nameAr: "الوسط",
      areaType: "POLYGON",
      cityId: "city-1",
      neighborhoodId: "neighborhood-1",
      geoJson: "{}",
      deliveryFee: "8.50",
      minimumOrderAmount: "30.00",
    });
    expect(area).toMatchObject({
      areaType: "POLYGON",
      cityId: "city-1",
      neighborhoodId: "neighborhood-1",
      deliveryFee: "8.50",
      minimumOrderAmount: "30.00",
    });
  });
  it("adapts outlet records and renders bilingual management", () => {
    const outlet = adaptManagedOutlet({
      id: "00000000-0000-4000-8000-000000000001",
      ikalCompanyId: "00000000-0000-4000-8000-000000000001",
      brandId: "00000000-0000-4000-8000-000000000001",
      nameEn: "Luqma Abha",
      nameAr: "لقمة أبها",
      outletType: "PHYSICAL_BRANCH",
      city: "Abha",
      latitude: "18.260934",
      longitude: "42.617525",
      status: "ACTIVE",
      defaultOutlet: true,
    });
    expect(outlet.defaultOutlet).toBe(true);
    const { rerender } = render(
      <OutletsManagementPage
        locale="en"
        scope={scope}
        state={{ kind: "success", outlets: [outlet] }}
      />,
    );
    expect(
      screen.getByRole("heading", { name: "Outlet Management" }),
    ).toBeVisible();
    expect(
      screen.getByRole("link", { name: "View on Google Maps" }),
    ).toHaveAttribute(
      "href",
      "https://www.google.com/maps/search/?api=1&query=18.260934,42.617525",
    );
    expect(
      document.querySelectorAll(
        ".management-record-grid > .management-record-card",
      ),
    ).toHaveLength(1);
    rerender(<OutletsManagementPage locale="ar" scope={scope} />);
    expect(screen.getByRole("heading", { name: "إدارة الفروع" })).toBeVisible();
  });

  it("builds map links only for valid outlet coordinates", () => {
    expect(
      outletGoogleMapsUrl({
        latitude: "18.260934",
        longitude: "42.617525",
      }),
    ).toBe(
      "https://www.google.com/maps/search/?api=1&query=18.260934,42.617525",
    );
    expect(outletGoogleMapsUrl({ latitude: null, longitude: null })).toBeNull();
    expect(
      outletGoogleMapsUrl({ latitude: "91", longitude: "42.617525" }),
    ).toBeNull();
  });

  it("lets managers view and edit an outlet's branch location", () => {
    const outlet = adaptManagedOutlet({
      id: "outlet",
      ikalCompanyId: "company",
      brandId: "brand",
      nameEn: "Luqma Abha",
      nameAr: "لقمة أبها",
      outletType: "PHYSICAL_BRANCH",
      latitude: "18.260934",
      longitude: "42.617525",
      status: "ACTIVE",
    });
    render(
      <OutletsManagementPage
        canManage
        locale="en"
        scope={scope}
        state={{ kind: "success", outlets: [outlet] }}
      />,
    );

    fireEvent.click(screen.getByRole("button", { name: "Edit" }));

    expect(
      screen.getByRole("link", {
        name: "View current location on Google Maps",
      }),
    ).toHaveAttribute(
      "href",
      "https://www.google.com/maps/search/?api=1&query=18.260934,42.617525",
    );
    expect(screen.getByRole("spinbutton", { name: "Latitude" })).toHaveValue(
      18.260934,
    );
    expect(screen.getByRole("spinbutton", { name: "Longitude" })).toHaveValue(
      42.617525,
    );
  });
});
