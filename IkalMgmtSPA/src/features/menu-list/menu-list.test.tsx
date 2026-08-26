import {
  fireEvent,
  render,
  screen,
  waitFor,
  within,
} from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { MemoryRouter } from "react-router-dom";
import type { CurrentScope } from "@shared/scope/current-scope";
import { MenuDetailPage } from "./MenuDetailPage";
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
  version: 3,
};

function adaptedMenu() {
  const menu = adaptMenuList([dto])[0];
  if (menu === undefined) throw new Error("Expected adapted menu");
  return menu;
}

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
        version: 3,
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
      <MemoryRouter>
        <MenuListPage
          locale="en"
          scope={scope}
          state={{ kind: "success", menus, canManage: false }}
        />
      </MemoryRouter>,
    );
    expect(screen.getByText("Main Menu")).toBeInTheDocument();
    expect(
      screen.queryByRole("button", { name: "Edit" }),
    ).not.toBeInTheDocument();
    rerender(
      <MemoryRouter>
        <MenuListPage
          locale="ar"
          scope={scope}
          state={{ kind: "success", menus, canManage: true }}
        />
      </MemoryRouter>,
    );
    expect(screen.getByText("القائمة الرئيسية")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "تعديل" })).toBeInTheDocument();
  });

  it("groups card content and actions with spacing hooks", () => {
    render(
      <MemoryRouter>
        <MenuListPage
          locale="en"
          scope={scope}
          state={{
            kind: "success",
            menus: adaptMenuList([dto]),
            canManage: true,
          }}
        />
      </MemoryRouter>,
    );

    const card = screen
      .getByRole("link", { name: "View detail" })
      .closest(".menu-card");
    expect(card?.querySelector(".menu-card__status")).toHaveTextContent(
      "ACTIVE",
    );
    expect(
      screen.getByRole("button", { name: "Edit" }).parentElement,
    ).toHaveClass("menu-card__actions");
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
      <MemoryRouter>
        <MenuListPage
          locale="ar"
          scope={scope}
          state={{ kind: "success", menus, canManage: false }}
        />
      </MemoryRouter>,
    );
    expect(screen.getByText("القائمة الرئيسية")).toBeInTheDocument();
    expect(screen.queryByText("b")).not.toBeInTheDocument();
    rerender(
      <MemoryRouter>
        <MenuListPage
          locale="en"
          scope={scope}
          state={{ kind: "success", menus, canManage: false }}
        />
      </MemoryRouter>,
    );
    expect(screen.getByText("Main Menu")).toBeInTheDocument();
    expect(screen.getByRole("searchbox", { name: "Search" })).toHaveAttribute(
      "placeholder",
      "Search",
    );
    expect(screen.getByRole("combobox", { name: "Status" })).toHaveDisplayValue(
      "Status: All",
    );
  });

  it("renders the category tree and creates a child from one bilingual icon card", async () => {
    const onCreateCategory = vi.fn().mockResolvedValue(undefined);
    const onUploadCategoryIcon = vi
      .fn()
      .mockResolvedValue("00000000-0000-0000-0000-000000000002");
    const { container } = render(
      <MemoryRouter>
        <MenuDetailPage
          locale="en"
          scope={scope}
          state={{ kind: "success", menu: adaptedMenu() }}
          canManage
          onCreateCategory={onCreateCategory}
          onUploadCategoryIcon={onUploadCategoryIcon}
          categories={[
            {
              id: "root",
              menuId: "m",
              parentCategoryId: null,
              nameEn: "Meals",
              nameAr: "الوجبات",
              iconFileId: "00000000-0000-0000-0000-000000000001",
              sortOrder: 0,
              status: "ACTIVE",
              version: 2,
            },
            {
              id: "child",
              menuId: "m",
              parentCategoryId: "root",
              nameEn: "Breakfast",
              nameAr: "الإفطار",
              iconFileId: null,
              sortOrder: 0,
              status: "ACTIVE",
              version: 4,
            },
          ]}
        />
      </MemoryRouter>,
    );
    expect(screen.getByText("Breakfast")).toBeInTheDocument();
    expect(
      screen.getByRole("button", { name: "Create category" }).parentElement,
    ).toHaveClass("menu-detail-section__header");
    expect(
      screen.getByRole("button", { name: "Create item" }).parentElement,
    ).toHaveClass("menu-detail-section__header");
    expect(
      screen.getAllByRole("button", { name: "Add child" })[0]?.parentElement,
    ).toHaveClass("menu-category__actions");
    const categoryCards = screen
      .getAllByRole("article")
      .filter((article) => article.classList.contains("menu-category-card"));
    expect(categoryCards).toHaveLength(2);
    expect(categoryCards[0]).toHaveTextContent("Meals");
    expect(categoryCards[1]).toHaveTextContent("Breakfast");
    const categoryIcon = container.querySelector(".menu-category__icon img");
    const categoryIconUrl = new URL(categoryIcon?.getAttribute("src") ?? "");
    expect(categoryIconUrl.origin).toBe("http://localhost:8080");
    expect(categoryIconUrl.pathname).toContain("menu-categories/root/icon");
    expect(categoryIconUrl.searchParams.get("v")).toBe(
      "00000000-0000-0000-0000-000000000001",
    );
    expect(categoryCards[1]?.parentElement?.parentElement).toHaveClass(
      "menu-category-list--nested",
    );

    const addChildButton = screen
      .getAllByRole("button", { name: "Add child" })
      .at(0);
    expect(addChildButton).toBeDefined();
    if (addChildButton === undefined) throw new Error("Add child is missing");
    fireEvent.click(addChildButton);
    const dialog = screen.getByRole("dialog", {
      name: "Create child category",
    });
    expect(within(dialog).getByLabelText("الاسم بالعربية")).toBeVisible();
    expect(within(dialog).getByLabelText("English name")).toBeVisible();
    expect(within(dialog).getByLabelText("Icon")).toBeVisible();
    fireEvent.change(within(dialog).getByLabelText("الاسم بالعربية"), {
      target: { value: "الموسمية" },
    });
    fireEvent.change(within(dialog).getByLabelText("English name"), {
      target: { value: "Seasonal" },
    });
    fireEvent.change(within(dialog).getByLabelText("Icon"), {
      target: {
        files: [new File(["webp"], "seasonal.webp", { type: "image/webp" })],
      },
    });
    await waitFor(() => {
      expect(onUploadCategoryIcon).toHaveBeenCalled();
    });
    fireEvent.click(
      within(dialog).getByRole("button", { name: "Create category" }),
    );
    await waitFor(() => {
      expect(onCreateCategory).toHaveBeenCalledWith({
        parentCategoryId: "root",
        nameAr: "الموسمية",
        nameEn: "Seasonal",
        iconFileId: "00000000-0000-0000-0000-000000000002",
      });
    });
  });

  it("edits bilingual category names and confirms item removals", async () => {
    const category = {
      id: "category-a",
      menuId: "m",
      parentCategoryId: null,
      nameEn: "Meals",
      nameAr: "الوجبات",
      iconFileId: "00000000-0000-0000-0000-000000000001",
      sortOrder: 0,
      status: "ACTIVE",
      version: 2,
    } as const;
    const onUpdateCategory = vi.fn().mockResolvedValue(undefined);
    render(
      <MemoryRouter>
        <MenuDetailPage
          locale="en"
          scope={scope}
          state={{ kind: "success", menu: adaptedMenu() }}
          canManage
          categories={[category]}
          items={[
            {
              id: "item-a",
              menuCategoryId: category.id,
              displayNameEn: "Burger",
              displayNameAr: "برجر",
              status: "ACTIVE",
            },
            {
              id: "item-b",
              menuCategoryId: "category-b",
              displayNameEn: "Pizza",
              displayNameAr: "بيتزا",
              status: "ACTIVE",
            },
          ]}
          onUpdateCategory={onUpdateCategory}
        />
      </MemoryRouter>,
    );

    fireEvent.click(screen.getByRole("button", { name: "Edit" }));
    const dialog = screen.getByRole("dialog", { name: "Edit category" });
    expect(dialog).toBeVisible();
    expect(screen.getByLabelText("English name")).toHaveValue("Meals");
    expect(screen.getByLabelText("الاسم بالعربية")).toHaveValue("الوجبات");
    expect(screen.getByAltText("Category icon preview")).toBeVisible();
    expect(within(dialog).getByText("Burger")).toBeVisible();
    fireEvent.click(
      within(dialog).getByRole("button", { name: "Add existing items" }),
    );
    expect(within(dialog).getByText("Pizza")).toBeVisible();
    fireEvent.click(within(dialog).getByRole("checkbox", { name: "Add" }));

    fireEvent.change(screen.getByLabelText("English name"), {
      target: { value: "Main meals" },
    });
    fireEvent.change(screen.getByLabelText("الاسم بالعربية"), {
      target: { value: "الوجبات الرئيسية" },
    });
    fireEvent.click(
      screen.getByRole("button", { name: "Remove (deactivate)" }),
    );
    expect(
      screen.getByRole("button", { name: "Undo removal" }),
    ).toHaveAttribute("aria-pressed", "true");
    fireEvent.click(screen.getByRole("button", { name: "Confirm changes" }));

    await waitFor(() => {
      expect(onUpdateCategory).toHaveBeenCalledWith({
        category,
        nameEn: "Main meals",
        nameAr: "الوجبات الرئيسية",
        iconFileId: "00000000-0000-0000-0000-000000000001",
        addItemIds: ["item-b"],
        removeItemIds: ["item-a"],
      });
    });
    expect(screen.queryByRole("dialog")).not.toBeInTheDocument();
  });

  it("renders a dedicated detail conflict state", () => {
    render(
      <MenuDetailPage locale="en" scope={scope} state={{ kind: "conflict" }} />,
    );
    expect(screen.getByRole("status")).toHaveTextContent("review and reapply");
  });
});
