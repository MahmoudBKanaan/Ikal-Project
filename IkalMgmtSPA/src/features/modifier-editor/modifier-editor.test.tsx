import { describe, expect, it, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { ModifierEditorPage } from "./ModifierEditorPage";
import { Permission } from "@shared/permissions/permission-catalogue";
import { generatedOperationDescriptor } from "@shared/api/adapters/generated-operations";
import {
  adaptItemModifierAssignment,
  adaptModifier,
  adaptModifierGroup,
  adaptSpecification,
  adaptSpecificationGroup,
  adaptSpecificationGroupOption,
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

  it("adapts numeric price deltas from the backend contract", () => {
    expect(
      adaptModifier({
        id: "modifier",
        modifierGroupId: "group",
        nameEn: "Cheese",
        nameAr: "جبن",
        priceDelta: 2.5,
        status: "ACTIVE",
      }).priceDelta,
    ).toBe("2.5000");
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
    expect(modifierEditorAccess(new Set([Permission.MenuRead]))).toEqual({
      mayLoad: true,
      mayMutate: false,
    });
    expect(
      modifierEditorAccess(new Set([Permission.MenuModifierManage])),
    ).toEqual({ mayLoad: false, mayMutate: true });
    expect(
      modifierEditorAccess(new Set([Permission.MenuManage])).mayMutate,
    ).toBe(false);
  });

  it("uses the generated canonical group, option, lifecycle and assignment paths", () => {
    const menuApi = ["/api", "/v1/menu"].join("");
    expect(generatedOperationDescriptor("searchModifierGroups")).toBe(
      `GET ${menuApi}/modifier-groups`,
    );
    expect(generatedOperationDescriptor("transitionModifierOption")).toBe(
      `POST ${menuApi}/modifier-options/{id}/{action}`,
    );
    expect(
      generatedOperationDescriptor("reorderSpecificationGroupOptions"),
    ).toBe(`POST ${menuApi}/specification-groups/{id}/options/reorder`);
    expect(generatedOperationDescriptor("assignModifierGroupToItem")).toBe(
      `POST ${menuApi}/items/{itemId}/modifier-groups`,
    );
    expect(generatedOperationDescriptor("assignSpecificationGroupToItem")).toBe(
      `POST ${menuApi}/items/{itemId}/specification-groups/{groupId}`,
    );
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
      specificationAssignments: [],
      canManage: true,
    } as const;
    const { rerender } = render(
      <ModifierEditorPage locale="en" scope={scope} state={success} />,
    );
    expect(screen.getByText("Sauces")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Create group" })).toBeEnabled();
    expect(screen.getByRole("button", { name: "Add option" })).toBeEnabled();
    expect(screen.getByText(/Manage min\/max rules/)).toBeInTheDocument();
    expect(
      screen.getByRole("heading", { name: "Specification groups and options" }),
    ).toBeInTheDocument();
    expect(screen.queryByText("brand")).not.toBeInTheDocument();

    rerender(<ModifierEditorPage locale="ar" scope={scope} state={success} />);
    expect(screen.getByText("الصلصات")).toBeInTheDocument();
    expect(
      screen.getByRole("heading", { name: "محرر الإضافات" }),
    ).toBeInTheDocument();
  });

  it("renders the separate specification group and ordered option editor", () => {
    const specificationGroup = adaptSpecificationGroup({
      id: "spec-group",
      brandId: "brand",
      nameEn: "Serving size",
      nameAr: "حجم الوجبة",
      required: true,
      minSelections: 1,
      maxSelections: 1,
      status: "ACTIVE",
      version: 3,
    });
    const option = adaptSpecificationGroupOption({
      id: "large",
      specificationGroupId: "spec-group",
      nameEn: "Large",
      nameAr: "كبير",
      priceDelta: "3.0000",
      sortOrder: 2,
      defaultOption: true,
      status: "ACTIVE",
      version: 1,
    });
    render(
      <ModifierEditorPage
        locale="en"
        scope={scope}
        state={{
          kind: "success",
          groups: [],
          modifiers: [],
          specifications: [],
          specificationOptions: [],
          assignments: [],
          specificationAssignments: [],
          specificationGroups: [specificationGroup],
          specificationGroupOptions: [option],
          canManage: true,
        }}
      />,
    );
    expect(screen.getByText("Serving size")).toBeInTheDocument();
    expect(screen.getByText(/Large \(3.0000\).*Default/)).toBeInTheDocument();
    expect(
      screen.getByRole("button", { name: "Create specification group" }),
    ).toBeEnabled();
    expect(
      screen.getByRole("button", { name: "Add specification option" }),
    ).toBeEnabled();
  });

  it("opens and saves the specification group editor directly below its card", async () => {
    const user = userEvent.setup();
    const specificationGroup = adaptSpecificationGroup({
      id: "spec-group",
      brandId: "brand",
      nameEn: "Serving size",
      nameAr: "حجم الوجبة",
      required: true,
      minSelections: 1,
      maxSelections: 1,
      status: "ACTIVE",
      version: 3,
    });
    const onEditSpecificationGroup = vi.fn(() => Promise.resolve(true));
    render(
      <ModifierEditorPage
        locale="en"
        scope={scope}
        state={{
          kind: "success",
          groups: [],
          modifiers: [],
          specifications: [],
          specificationOptions: [],
          assignments: [],
          specificationAssignments: [],
          specificationGroups: [specificationGroup],
          specificationGroupOptions: [],
          canManage: true,
        }}
        onEditSpecificationGroup={onEditSpecificationGroup}
      />,
    );

    const card = screen
      .getByRole("heading", { name: "Serving size" })
      .closest("article");
    const editButton = card?.querySelector("button");
    expect(card).not.toBeNull();
    expect(editButton).not.toBeNull();
    if (!editButton) throw new Error("Specification group edit button missing");
    await user.click(editButton);

    const inlineEditor = screen.getByTestId("modifier-inline-editor");
    expect(card?.nextElementSibling).toBe(inlineEditor);
    expect(
      screen.getByRole("heading", { name: "Edit specification group" }),
    ).toBeInTheDocument();
    expect(screen.getByLabelText("English name")).toHaveValue("Serving size");

    await user.clear(screen.getByLabelText("English name"));
    await user.type(screen.getByLabelText("English name"), "Meal size");
    await user.click(screen.getByRole("button", { name: "Save group" }));

    expect(onEditSpecificationGroup).toHaveBeenCalledWith(specificationGroup, {
      nameEn: "Meal size",
      nameAr: "حجم الوجبة",
      required: true,
      minSelections: 1,
      maxSelections: 1,
    });
    expect(screen.queryByTestId("modifier-inline-editor")).toBeNull();
  });

  it("creates a validated bilingual modifier group from the in-page form", async () => {
    const user = userEvent.setup();
    const onCreateGroup = vi.fn(() => Promise.resolve(true));
    render(
      <ModifierEditorPage
        locale="en"
        scope={scope}
        state={{
          kind: "success",
          groups: [],
          modifiers: [],
          specifications: [],
          specificationOptions: [],
          assignments: [],
          specificationAssignments: [],
          canManage: true,
        }}
        onCreateGroup={onCreateGroup}
      />,
    );
    await user.click(screen.getByRole("button", { name: "Create group" }));
    await user.type(screen.getByLabelText("English name"), "Sauces");
    await user.type(screen.getByLabelText("Arabic name"), "الصلصات");
    await user.clear(screen.getByLabelText("Minimum selections"));
    await user.type(screen.getByLabelText("Minimum selections"), "1");
    await user.click(screen.getByLabelText("This group is required"));
    await user.click(screen.getByRole("button", { name: "Save group" }));
    expect(onCreateGroup).toHaveBeenCalledWith({
      nameEn: "Sauces",
      nameAr: "الصلصات",
      required: true,
      minSelections: 1,
      maxSelections: 1,
      options: [],
    });
  });

  it("offers named text choices while creating a modifier group", async () => {
    const user = userEvent.setup();
    render(
      <ModifierEditorPage
        locale="en"
        scope={scope}
        state={{
          kind: "success",
          groups: [],
          modifiers: [],
          specifications: [],
          specificationOptions: [],
          assignments: [],
          specificationAssignments: [],
          canManage: true,
        }}
      />,
    );
    await user.click(screen.getByRole("button", { name: "Create group" }));
    expect(screen.getByText(/numbers above only control/i)).toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: "Add text option" }));
    expect(screen.getByLabelText("Option 1 English")).toBeInTheDocument();
    expect(screen.getByLabelText("Option 1 Arabic")).toBeInTheDocument();
    expect(screen.getByLabelText("Price adjustment")).toHaveValue("0.0000");
  });

  it("confirms a successful item assignment", async () => {
    const user = userEvent.setup();
    const group = adaptModifierGroup({
      id: "group",
      brandId: "brand",
      nameEn: "Sugar",
      nameAr: "السكر",
      required: false,
      minSelections: 0,
      maxSelections: 1,
      status: "ACTIVE",
    });
    const onAssignModifierGroup = vi.fn(() => Promise.resolve(true));
    render(
      <ModifierEditorPage
        locale="en"
        scope={scope}
        state={{
          kind: "success",
          groups: [group],
          modifiers: [],
          specifications: [],
          specificationOptions: [],
          assignments: [],
          specificationAssignments: [],
          itemChoices: [{ id: "item", name: { en: "Coffee", ar: "قهوة" } }],
          canManage: true,
        }}
        onAssignModifierGroup={onAssignModifierGroup}
      />,
    );
    await user.selectOptions(screen.getByLabelText("Menu item"), "item");
    await user.click(screen.getByRole("button", { name: "Assign to item" }));
    expect(onAssignModifierGroup).toHaveBeenCalledWith("item", "group", 0);
    expect(
      await screen.findByRole("button", { name: "Remove from item" }),
    ).toBeEnabled();
  });

  it("removes existing modifier and specification assignments for an embedded item", async () => {
    const user = userEvent.setup();
    const modifierGroup = adaptModifierGroup({
      id: "modifier-group",
      brandId: "brand",
      nameEn: "Sauces",
      nameAr: "الصلصات",
      required: false,
      minSelections: 0,
      maxSelections: 2,
      status: "ACTIVE",
    });
    const specificationGroup = adaptSpecificationGroup({
      id: "specification-group",
      brandId: "brand",
      nameEn: "Size",
      nameAr: "الحجم",
      required: true,
      minSelections: 1,
      maxSelections: 1,
      status: "ACTIVE",
    });
    const onUnassignModifierGroup = vi.fn(() => Promise.resolve(true));
    const onUnassignSpecificationGroup = vi.fn(() => Promise.resolve(true));

    render(
      <ModifierEditorPage
        embedded
        fixedItemId="item"
        locale="en"
        scope={scope}
        state={{
          kind: "success",
          groups: [modifierGroup],
          modifiers: [],
          specifications: [],
          specificationOptions: [],
          assignments: [
            {
              id: "modifier-assignment",
              itemId: "item",
              groupId: "modifier-group",
              sortOrder: 0,
            },
          ],
          specificationAssignments: [
            {
              id: "specification-assignment",
              itemId: "item",
              groupId: "specification-group",
              sortOrder: 1,
            },
          ],
          specificationGroups: [specificationGroup],
          specificationGroupOptions: [],
          canManage: true,
        }}
        onUnassignModifierGroup={onUnassignModifierGroup}
        onUnassignSpecificationGroup={onUnassignSpecificationGroup}
      />,
    );

    expect(
      screen.getByRole("heading", { name: "Modifiers and specifications" }),
    ).toBeInTheDocument();
    const removeButtons = screen.getAllByRole("button", {
      name: "Remove from item",
    });
    expect(removeButtons).toHaveLength(2);
    for (const button of removeButtons) await user.click(button);
    expect(onUnassignModifierGroup).toHaveBeenCalledWith(
      "item",
      "modifier-group",
    );
    expect(onUnassignSpecificationGroup).toHaveBeenCalledWith(
      "item",
      "specification-group",
    );
  });

  it("creates a specification option with price, order, and default choice", async () => {
    const user = userEvent.setup();
    const group = adaptSpecificationGroup({
      id: "spec-group",
      brandId: "brand",
      nameEn: "Size",
      nameAr: "الحجم",
      required: false,
      minSelections: 0,
      maxSelections: 1,
      status: "DRAFT",
      version: 1,
    });
    const onCreateSpecificationOption = vi.fn(() => Promise.resolve(true));
    render(
      <ModifierEditorPage
        locale="en"
        scope={scope}
        state={{
          kind: "success",
          groups: [],
          modifiers: [],
          specifications: [],
          specificationOptions: [],
          assignments: [],
          specificationAssignments: [],
          specificationGroups: [group],
          specificationGroupOptions: [],
          canManage: true,
        }}
        onCreateSpecificationOption={onCreateSpecificationOption}
      />,
    );
    await user.click(
      screen.getByRole("button", { name: "Add specification option" }),
    );
    await user.type(screen.getByLabelText("English name"), "Large");
    await user.type(screen.getByLabelText("Arabic name"), "كبير");
    await user.clear(screen.getByLabelText("Price delta"));
    await user.type(screen.getByLabelText("Price delta"), "3.5000");
    await user.clear(screen.getByLabelText("Display order"));
    await user.type(screen.getByLabelText("Display order"), "2");
    await user.click(screen.getByLabelText("Default option"));
    await user.click(screen.getByRole("button", { name: "Save option" }));
    expect(onCreateSpecificationOption).toHaveBeenCalledWith(group, {
      nameEn: "Large",
      nameAr: "كبير",
      priceDelta: "3.5000",
      sortOrder: 2,
      defaultOption: true,
    });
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
          specificationAssignments: [],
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
