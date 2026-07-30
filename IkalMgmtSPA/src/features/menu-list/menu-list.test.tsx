import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import type { CurrentScope } from "@shared/scope/current-scope";
import { MenuListPage } from "./MenuListPage";
import {
  adaptMenuList,
  isStaleMenuVersion,
  menuListQueryKey,
  stableSortMenus,
} from "./model";
import { confirmMenuDeactivation } from "./lifecycle";

const scope: CurrentScope = {
  company: { id: "c", label: "Company" },
  legalEntity: null,
  brand: { id: "b", label: "Brand" },
  outlet: null,
  kitchen: null,
};
const dto = {
  id: "m",
  brandId: "b",
  nameEn: "Main Menu",
  nameAr: "القائمة الرئيسية",
  status: "ACTIVE",
};

describe("Menu List", () => {
  it("adapts the verified backend response", () => {
    expect(adaptMenuList([dto])).toEqual([
      {
        id: "m",
        brandId: "b",
        name: { ar: "القائمة الرئيسية", en: "Main Menu" },
        status: "ACTIVE",
        categoryCount: null,
        itemCount: null,
        version: null,
        deactivationImpactWarning: null,
      },
    ]);
  });

  it("uses stable name sorting and detects optimistic-version conflicts", () => {
    const menus = adaptMenuList([
      { ...dto, id: "2", nameEn: "Zulu" },
      { ...dto, id: "1", nameEn: "Alpha" },
    ]);
    expect(stableSortMenus(menus).map((menu) => menu.id)).toEqual(["1", "2"]);
    expect(isStaleMenuVersion(2, 3)).toBe(true);
    expect(isStaleMenuVersion(null, 3)).toBe(false);
  });

  it("refuses deactivation without a backend impact warning and confirmation", () => {
    const confirm = vi.fn(() => true);
    expect(confirmMenuDeactivation(null, confirm)).toBe(false);
    expect(confirm).not.toHaveBeenCalled();
    expect(confirmMenuDeactivation("This affects active items", confirm)).toBe(
      true,
    );
  });
  it("keys reads by all scope identifiers", () => {
    expect(menuListQueryKey(scope)).toEqual([
      "menu",
      "list",
      "c",
      null,
      "b",
      null,
      null,
    ]);
  });
  it("keeps manage actions separate from read visibility", () => {
    const menus = adaptMenuList([dto]);
    const { rerender } = render(
      <MenuListPage
        locale="en"
        scope={scope}
        state={{ kind: "success", menus, canManage: false }}
      />,
    );
    expect(screen.getByText("Main Menu")).toBeInTheDocument();
    expect(
      screen.queryByRole("button", { name: "Edit" }),
    ).not.toBeInTheDocument();
    rerender(
      <MenuListPage
        locale="ar"
        scope={scope}
        state={{ kind: "success", menus, canManage: true }}
      />,
    );
    expect(screen.getByText("القائمة الرئيسية")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "تعديل" })).toBeInTheDocument();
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
    render(<MenuListPage locale="en" scope={scope} state={{ kind }} />);
    expect(screen.getByRole("status")).toBeInTheDocument();
  });

  it("renders Arabic and English without exposing raw brand identifiers", () => {
    const menus = adaptMenuList([dto]);
    const { rerender } = render(
      <MenuListPage
        locale="ar"
        scope={scope}
        state={{ kind: "success", menus, canManage: false }}
      />,
    );
    expect(screen.getByText("القائمة الرئيسية")).toBeInTheDocument();
    expect(screen.queryByText("b")).not.toBeInTheDocument();
    rerender(
      <MenuListPage
        locale="en"
        scope={scope}
        state={{ kind: "success", menus, canManage: false }}
      />,
    );
    expect(screen.getByText("Main Menu")).toBeInTheDocument();
  });
});
