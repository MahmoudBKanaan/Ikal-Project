import { describe, expect, it } from "vitest";
import { render, screen } from "@testing-library/react";
import { ModifierEditorPage } from "./ModifierEditorPage";
import {
  adaptItemModifierAssignment,
  adaptModifier,
  adaptModifierGroup,
  adaptSpecification,
  adaptSpecificationOption,
  modifierEditorAccess,
  modifierEditorQueryKey,
  validateModifierSelectionRules,
} from "./model";

const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: { id: "legal", label: "Legal" },
  brand: { id: "brand", label: "Brand" },
  outlet: { id: "outlet", label: "Outlet" },
  kitchen: { id: "kitchen", label: "Kitchen" },
} as const;

describe("Modifier Editor contract", () => {
  it("adapts group and modifier projections without persistence fields", () => {
    expect(
      adaptModifierGroup({
        id: "group",
        brandId: "brand",
        nameEn: "Sauces",
        nameAr: "الصلصات",
        required: false,
        minSelections: 0,
        maxSelections: 2,
        status: "ACTIVE",
        persistenceField: "ignored",
      }),
    ).toMatchObject({
      id: "group",
      name: { en: "Sauces", ar: "الصلصات" },
      maximumSelections: 2,
    });
    expect(
      adaptModifier({
        id: "modifier",
        modifierGroupId: "group",
        nameEn: "Cheese",
        nameAr: "جبن",
        priceDelta: "2.5000",
        status: "ACTIVE",
      }).priceDelta,
    ).toBe("2.5000");
    expect(
      adaptModifier({
        id: "discount",
        modifierGroupId: "group",
        nameEn: "Discount",
        nameAr: "خصم",
        priceDelta: "-1.2500",
        status: "ACTIVE",
      }).priceDelta,
    ).toBe("-1.2500");
  });

  it("rejects numeric price deltas", () => {
    expect(() =>
      adaptModifier({
        id: "modifier",
        modifierGroupId: "group",
        nameEn: "Cheese",
        nameAr: "جبن",
        priceDelta: 2.5,
        status: "ACTIVE",
      }),
    ).toThrow("decimal string");
  });

  it("validates minimum and maximum selection order", () => {
    expect(() =>
      adaptModifierGroup({
        id: "group",
        brandId: "brand",
        nameEn: "Sauces",
        nameAr: "الصلصات",
        required: true,
        minSelections: 3,
        maxSelections: 2,
        status: "ACTIVE",
      }),
    ).toThrow("cannot exceed");
  });

  it("checks option counts locally without claiming backend authority", () => {
    expect(
      validateModifierSelectionRules({
        required: true,
        minimumSelections: 0,
        maximumSelections: 4,
        optionCount: 2,
      }),
    ).toEqual({
      valid: false,
      errors: [
        "maximum-exceeds-option-count",
        "required-group-needs-selection",
      ],
    });
    expect(
      validateModifierSelectionRules({
        required: false,
        minimumSelections: 0,
        maximumSelections: 2,
        optionCount: 2,
      }).valid,
    ).toBe(true);
  });

  it("keys reads by every canonical scope dimension", () => {
    expect(modifierEditorQueryKey(scope)).toEqual([
      "menu",
      "modifier-editor",
      "company",
      "legal",
      "brand",
      "outlet",
      "kitchen",
    ]);
  });

  it("separates read and mutation permissions", () => {
    expect(modifierEditorAccess(new Set(["menu.read"]))).toEqual({
      mayLoad: true,
      mayMutate: false,
    });
  });

  it("adapts specification, option, and item assignment projections", () => {
    expect(
      adaptSpecification({
        id: "spec",
        menuItemId: "item",
        nameEn: "Size",
        nameAr: "الحجم",
        type: "SIZE",
        required: true,
      }),
    ).toMatchObject({
      itemId: "item",
      name: { en: "Size", ar: "الحجم" },
      type: "SIZE",
    });
    expect(
      adaptSpecificationOption({
        id: "option",
        specificationId: "spec",
        nameEn: "Large",
        nameAr: "كبير",
        priceDelta: "3.0000",
        sortOrder: 1,
        defaultOption: false,
      }),
    ).toMatchObject({ priceDelta: "3.0000", sortOrder: 1 });
    expect(
      adaptItemModifierAssignment({
        id: "assignment",
        menuItemId: "item",
        modifierGroupId: "group",
        sortOrder: 2,
      }),
    ).toEqual({
      id: "assignment",
      itemId: "item",
      groupId: "group",
      sortOrder: 2,
    });
  });

  it("renders bilingual management controls and equivalent group cards", () => {
    const group = adaptModifierGroup({
      id: "group",
      brandId: "brand",
      nameEn: "Sauces",
      nameAr: "الصلصات",
      required: false,
      minSelections: 0,
      maxSelections: 2,
      status: "ACTIVE",
    });
    const success = {
      kind: "success",
      groups: [group],
      modifiers: [],
      specifications: [],
      specificationOptions: [],
      assignments: [],
      canManage: true,
    } as const;
    const { rerender } = render(
      <ModifierEditorPage locale="en" scope={scope} state={success} />,
    );
    expect(screen.getByLabelText("Arabic name")).toHaveAttribute("dir", "rtl");
    expect(screen.getByLabelText("English name")).toHaveAttribute("dir", "ltr");
    expect(screen.getByText("Sauces")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Create group" })).toBeEnabled();
    expect(screen.getByRole("button", { name: "Add option" })).toBeEnabled();
    expect(
      screen.getByText("Currency code is absent from the modifier contract."),
    ).toBeInTheDocument();
    expect(screen.queryByText("brand")).not.toBeInTheDocument();

    rerender(<ModifierEditorPage locale="ar" scope={scope} state={success} />);
    expect(screen.getByText("الصلصات")).toBeInTheDocument();
    expect(
      screen.getByRole("heading", { name: "محرر الإضافات" }),
    ).toBeInTheDocument();
  });

  it("marks the customer-experience draft preview as unsaved and non-authoritative", () => {
    render(
      <ModifierEditorPage
        draftPreview={{
          groupName: { ar: "الصلصات", en: "Sauces" },
          required: true,
          minimumSelections: 1,
          maximumSelections: 2,
          options: [
            {
              name: { ar: "جبن", en: "Cheese" },
              exactPriceDelta: adaptModifier({
                id: "modifier",
                modifierGroupId: "group",
                nameEn: "Cheese",
                nameAr: "جبن",
                priceDelta: "2.5000",
                status: "ACTIVE",
              }).priceDelta,
            },
          ],
        }}
        locale="en"
        scope={scope}
        state={{
          kind: "success",
          groups: [],
          modifiers: [],
          specifications: [],
          specificationOptions: [],
          assignments: [],
          canManage: false,
        }}
      />,
    );
    expect(screen.getByText("Unsaved changes")).toBeInTheDocument();
    expect(screen.getByText("Cheese")).toBeInTheDocument();
    expect(
      screen.getByText(
        "This local preview is non-authoritative and does not represent server state.",
      ),
    ).toHaveAttribute("role", "note");
  });

  it.each([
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
  ] as const)("renders the %s state", (kind) => {
    render(<ModifierEditorPage locale="en" scope={scope} state={{ kind }} />);
    expect(
      screen.getByRole(kind === "validation" ? "alert" : "status"),
    ).toBeInTheDocument();
  });
});
