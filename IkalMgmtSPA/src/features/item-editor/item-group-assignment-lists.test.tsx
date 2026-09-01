import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { ItemGroupAssignmentLists } from "./ItemGroupAssignmentLists";
import type {
  ModifierGroupViewModel,
  SpecificationGroupViewModel,
} from "../modifier-editor/model";

const modifierGroups: readonly ModifierGroupViewModel[] = [
  {
    id: "modifier-a",
    brandId: "brand",
    name: { en: "Sauces", ar: "الصلصات" },
    required: false,
    minimumSelections: 0,
    maximumSelections: 2,
    status: "ACTIVE",
    version: 1,
  },
  {
    id: "modifier-b",
    brandId: "brand",
    name: { en: "Extras", ar: "الإضافات" },
    required: false,
    minimumSelections: 0,
    maximumSelections: 3,
    status: "INACTIVE",
    version: 1,
  },
];

const specificationGroups: readonly SpecificationGroupViewModel[] = [
  {
    id: "specification-a",
    brandId: "brand",
    name: { en: "Size", ar: "الحجم" },
    required: true,
    minimumSelections: 1,
    maximumSelections: 1,
    status: "ACTIVE",
    version: 1,
  },
];

describe("item group assignment lists", () => {
  it("shows two simple multi-choice lists and delegates assignment changes", () => {
    const onToggleModifierGroup = vi.fn();
    const onToggleSpecificationGroup = vi.fn();
    render(
      <ItemGroupAssignmentLists
        assignedModifierGroupIds={new Set(["modifier-a"])}
        assignedSpecificationGroupIds={new Set<string>()}
        canManage
        locale="en"
        modifierGroups={modifierGroups}
        onToggleModifierGroup={onToggleModifierGroup}
        onToggleSpecificationGroup={onToggleSpecificationGroup}
        specificationGroups={specificationGroups}
      />,
    );

    expect(
      screen.getByRole("group", { name: "Modifier groups" }),
    ).toBeVisible();
    expect(
      screen.getByRole("group", { name: "Specification groups" }),
    ).toBeVisible();
    expect(screen.queryByRole("button", { name: /create group/iu })).toBeNull();
    const sauces = screen.getByRole("checkbox", { name: "Sauces" });
    expect(sauces).toBeChecked();
    expect(sauces.nextElementSibling).toHaveClass(
      "item-assignment-checkbox-indicator",
    );

    fireEvent.click(sauces);
    fireEvent.click(screen.getByRole("checkbox", { name: "Size" }));

    expect(onToggleModifierGroup).toHaveBeenCalledWith("modifier-a", true);
    expect(onToggleSpecificationGroup).toHaveBeenCalledWith(
      "specification-a",
      false,
    );
  });

  it("keeps assignment choices visible but disabled for read-only users", () => {
    render(
      <ItemGroupAssignmentLists
        assignedModifierGroupIds={new Set<string>()}
        assignedSpecificationGroupIds={new Set<string>()}
        canManage={false}
        locale="en"
        modifierGroups={modifierGroups}
        onToggleModifierGroup={vi.fn()}
        onToggleSpecificationGroup={vi.fn()}
        specificationGroups={specificationGroups}
      />,
    );

    expect(screen.getAllByRole("checkbox")).toHaveLength(3);
    screen.getAllByRole("checkbox").forEach((checkbox) => {
      expect(checkbox).toBeDisabled();
    });
    expect(screen.getByText("Inactive")).toBeVisible();
  });
});
