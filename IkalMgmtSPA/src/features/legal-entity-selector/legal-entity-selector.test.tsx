import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";

import type { CurrentScope } from "@shared/scope/current-scope";
import { ikalLogoUrl } from "@shared/assets/portfolio-images";
import { LegalEntitySelectorPage } from "./LegalEntitySelectorPage";
import {
  adaptLegalEntityList,
  legalEntityListQueryKey,
  type LegalEntitySelectorState,
} from "./model";

const scope: CurrentScope = {
  company: { id: "company-1", label: "Company" },
  legalEntity: { id: "legal-1", label: "Legal" },
  brand: { id: "brand-1", label: "Brand" },
  outlet: { id: "outlet-1", label: "Outlet" },
  kitchen: { id: "kitchen-1", label: "Kitchen" },
};
const dto = {
  id: "legal-1",
  ikalCompanyId: "company-1",
  brandId: null,
  legalNameEn: "Test Legal Entity",
  legalNameAr: "كيان قانوني اختباري",
  commercialRegistrationNumber: "REDACTED",
  vatRegistrationNumber: "REDACTED",
  nationalAddress: "REDACTED",
  city: "Riyadh",
  countryCode: "SA",
  status: "ACTIVE",
  relatedBrands: [],
  relatedOutlets: [],
};

describe("Legal Entity Selector", () => {
  it("adapts only selector-safe fields from the backend response", () => {
    const result = adaptLegalEntityList([dto]);
    expect(result).toEqual([
      {
        id: "legal-1",
        companyId: "company-1",
        legacyBrandId: null,
        name: { ar: "كيان قانوني اختباري", en: "Test Legal Entity" },
        imageUrl: ikalLogoUrl,
        city: "Riyadh",
        status: "ACTIVE",
        linkedBrands: [],
        linkedOutletIds: [],
      },
    ]);
    expect(JSON.stringify(result)).not.toContain("REDACTED");
  });

  it("uses the public SPA Ikal logo and organizes the entity details", () => {
    render(
      <LegalEntitySelectorPage
        locale="en"
        scope={scope}
        state={{
          kind: "success",
          entities: adaptLegalEntityList([dto]),
          selectedId: "legal-1",
          companyWideAllowed: false,
        }}
      />,
    );

    expect(document.querySelector(".legal-entity-card-logo")).toHaveAttribute(
      "src",
      ikalLogoUrl,
    );
    expect(document.querySelector(".legal-entity-card-body")).toHaveTextContent(
      "Test Legal Entity",
    );
    expect(document.querySelector(".legal-entity-detail")).toHaveTextContent(
      "CityRiyadh",
    );
  });

  it("keys reads by all scope dimensions", () => {
    expect(legalEntityListQueryKey(scope)).toEqual([
      "legal-entities",
      "selector",
      "company-1",
      "legal-1",
      "brand-1",
      "outlet-1",
      "kitchen-1",
    ]);
  });

  it.each<Exclude<LegalEntitySelectorState["kind"], "success">>([
    "loading",
    "empty",
    "filtered-empty",
    "permission-limited",
    "validation",
    "conflict",
    "rate-limited",
    "integration-error",
    "offline",
    "disabled",
    "submitting",
  ])("renders the %s state", (kind) => {
    render(
      <LegalEntitySelectorPage locale="en" scope={scope} state={{ kind }} />,
    );
    expect(screen.getByRole("status")).toBeInTheDocument();
  });

  it("renders Arabic and selection without exposing legal identifiers", () => {
    render(
      <LegalEntitySelectorPage
        locale="ar"
        scope={scope}
        state={{
          kind: "success",
          entities: adaptLegalEntityList([dto]),
          selectedId: "legal-1",
          companyWideAllowed: false,
        }}
      />,
    );
    expect(screen.getByText("كيان قانوني اختباري")).toBeInTheDocument();
    expect(screen.getByText("Riyadh")).toBeInTheDocument();
    expect(screen.getByRole("button")).toHaveAttribute("aria-pressed", "true");
    expect(screen.queryByText("REDACTED")).not.toBeInTheDocument();
  });

  it("renders linked brands only when an authoritative projection supplies them", () => {
    const entity = adaptLegalEntityList([dto])[0];
    if (entity === undefined) throw new Error("Expected adapted legal entity");
    render(
      <LegalEntitySelectorPage
        locale="en"
        scope={scope}
        state={{
          kind: "success",
          entities: [
            {
              ...entity,
              linkedBrands: [
                {
                  id: "brand-1",
                  name: { ar: "علامة مرتبطة", en: "Linked Brand" },
                },
              ],
            },
          ],
          selectedId: null,
          companyWideAllowed: false,
        }}
      />,
    );
    expect(screen.getByText("Linked Brand")).toHaveAttribute("dir", "auto");
  });

  it("explains independence and exposes company-wide context only when granted", () => {
    render(
      <LegalEntitySelectorPage
        locale="en"
        scope={scope}
        state={{
          kind: "success",
          entities: [],
          selectedId: null,
          companyWideAllowed: true,
        }}
      />,
    );
    expect(screen.getByText(/independent concepts/u)).toBeInTheDocument();
    expect(
      screen.getByRole("button", { name: "Company-wide context" }),
    ).toBeInTheDocument();
  });
});
