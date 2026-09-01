import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { LegalEntitiesManagementPage } from "./LegalEntitiesManagementPage";
import { adaptManagedLegalEntity } from "./model";

const id = "00000000-0000-4000-8000-000000000001";
const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: null,
  brand: null,
  outlet: null,
  kitchen: null,
} as const;

describe("Legal entity management", () => {
  it("adapts backend records without treating the entity as a brand", () => {
    const entity = adaptManagedLegalEntity({
      id,
      ikalCompanyId: id,
      legalNameEn: "Ikal Trading",
      legalNameAr: "إيكال",
      commercialRegistrationNumber: "CR-1",
      vatRegistrationNumber: "3",
      nationalAddress: "Abha",
      city: "Abha",
      countryCode: "SA",
      status: "ACTIVE",
      version: 1,
      relatedBrands: [
        { id, nameEn: "Luqma", nameAr: "لقمة", status: "ACTIVE" },
      ],
      relatedOutlets: [],
    });
    expect(entity.nameEn).toBe("Ikal Trading");
    expect(entity.relatedBrands).toHaveLength(1);
  });

  it("renders bilingual list and opens an accessible create form", async () => {
    const user = userEvent.setup();
    const onCreate = vi.fn();
    const { rerender } = render(
      <LegalEntitiesManagementPage
        canManage
        canRead
        locale="en"
        onCreate={onCreate}
        scope={scope}
        state={{
          kind: "success",
          entities: [
            adaptManagedLegalEntity({
              id,
              ikalCompanyId: id,
              legalNameEn: "Ikal Trading",
              legalNameAr: "إيكال",
              commercialRegistrationNumber: "CR-1",
              vatRegistrationNumber: "VAT-3",
              nationalAddress: "King Fahd Road, Abha",
              city: "Abha",
              countryCode: "SA",
              street: "King Fahd Road",
              buildingNumber: "21",
              postalCode: "62521",
              status: "ACTIVE",
              version: 2,
              relatedBrands: [
                {
                  id: "brand-1",
                  nameEn: "Luqma",
                  nameAr: "لقمة",
                  status: "ACTIVE",
                },
              ],
              relatedOutlets: [],
            }),
          ],
        }}
      />,
    );
    expect(
      screen.getByRole("heading", { name: "Legal Entity Management" }),
    ).toBeVisible();
    expect(
      screen.getByRole("heading", { name: "Registration details" }),
    ).toBeVisible();
    expect(
      screen.getByRole("heading", { name: "Registered address" }),
    ).toBeVisible();
    expect(
      screen.getByRole("heading", { name: "Associated brands" }),
    ).toBeVisible();
    expect(screen.getByText("King Fahd Road, Abha")).toBeVisible();
    expect(screen.getByText("Luqma")).toBeVisible();
    expect(document.querySelectorAll(".legal-entity-data-block")).toHaveLength(
      9,
    );
    await user.click(
      screen.getByRole("button", { name: "Create legal entity" }),
    );
    expect(screen.getByRole("dialog")).toBeVisible();
    rerender(<LegalEntitiesManagementPage locale="ar" scope={scope} />);
    expect(
      screen.getByRole("heading", { name: "إدارة الكيانات القانونية" }),
    ).toBeVisible();
  });
});
