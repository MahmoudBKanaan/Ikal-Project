import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it } from "vitest";
import { KitchensManagementPage } from "./KitchensManagementPage";
import { KitchenEditPage } from "./KitchenEditPage";
import { adaptManagedKitchen } from "./model";

const scope = {
  company: { id: "company", label: "Company" },
  legalEntity: null,
  brand: { id: "brand", label: "Luqma" },
  outlet: { id: "outlet", label: "Abha" },
  kitchen: null,
} as const;

describe("Kitchen management", () => {
  it("adapts kitchen records and renders bilingual management", () => {
    const kitchen = adaptManagedKitchen({
      id: "00000000-0000-4000-8000-000000000001",
      ikalCompanyId: "00000000-0000-4000-8000-000000000001",
      outletId: "00000000-0000-4000-8000-000000000001",
      nameEn: "Luqma Kitchen",
      nameAr: "مطبخ لقمة",
      kitchenType: "SHARED_KITCHEN",
      capacityLevel: 3,
      status: "ACTIVE",
    });
    expect(kitchen.kitchenType).toBe("SHARED_KITCHEN");
    const { rerender } = render(
      <KitchensManagementPage
        locale="en"
        scope={scope}
        state={{ kind: "success", kitchens: [kitchen] }}
      />,
    );
    expect(
      screen.getByRole("heading", { name: "Kitchen Management" }),
    ).toBeVisible();
    expect(
      document.querySelectorAll(
        ".management-record-grid > .management-record-card",
      ),
    ).toHaveLength(1);
    rerender(<KitchensManagementPage locale="ar" scope={scope} />);
    expect(
      screen.getByRole("heading", { name: "إدارة المطابخ" }),
    ).toBeVisible();
  });

  it("opens kitchen editing on a dedicated populated page", () => {
    const kitchen = adaptManagedKitchen({
      id: "00000000-0000-4000-8000-000000000001",
      ikalCompanyId: "00000000-0000-4000-8000-000000000001",
      outletId: "00000000-0000-4000-8000-000000000002",
      nameEn: "Luqma Kitchen",
      nameAr: "مطبخ لقمة",
      routingKey: "LUQMA",
      kitchenType: "SHARED_KITCHEN",
      capacityLevel: 3,
      status: "ACTIVE",
    });
    const { unmount } = render(
      <MemoryRouter>
        <KitchensManagementPage
          canManage
          locale="en"
          scope={scope}
          state={{ kind: "success", kitchens: [kitchen] }}
        />
      </MemoryRouter>,
    );
    expect(screen.getByRole("link", { name: "Edit" })).toHaveAttribute(
      "href",
      `/brands/kitchens/${kitchen.id}/edit`,
    );

    unmount();
    render(
      <MemoryRouter>
        <KitchenEditPage
          canManage
          locale="en"
          scope={scope}
          state={{ kind: "success", kitchen }}
        />
      </MemoryRouter>,
    );
    expect(screen.getByRole("heading", { name: "Edit kitchen" })).toBeVisible();
    expect(screen.getByRole("textbox", { name: "English name" })).toHaveValue(
      "Luqma Kitchen",
    );
    expect(screen.getByRole("button", { name: "Save changes" })).toBeEnabled();
  });
});
