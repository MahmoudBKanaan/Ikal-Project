import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { opsModules } from "./catalog";
import { adaptOpsRecord } from "./model";
import { OpsModulePage } from "./OpsModulePage";

describe("ops module workspace", () => {
  it("adapts both document and report-definition shapes", () => {
    expect(
      adaptOpsRecord({
        id: "00000000-0000-4000-8000-000000000001",
        nameEn: "Welcome offer",
        nameAr: "عرض",
        status: "PUBLISHED",
        amount: "10.00",
        currency: "SAR",
      }).nameEn,
    ).toBe("Welcome offer");
    expect(adaptOpsRecord({ code: "orders", nameEn: "Orders" }).id).toBe(
      "orders",
    );
  });

  it("renders the bilingual workspace and create control", () => {
    render(
      <OpsModulePage
        canManage
        locale="en"
        module={opsModules.offers}
        state={{
          kind: "success",
          records: [
            adaptOpsRecord({
              id: "1",
              nameEn: "Welcome offer",
              nameAr: "عرض ترحيبي",
              status: "PUBLISHED",
            }),
          ],
        }}
      />,
    );
    expect(
      screen.getByRole("heading", { level: 1, name: "Offers and coupons" }),
    ).toBeVisible();
    expect(screen.getByRole("button", { name: "publish" })).toBeVisible();
  });

  it("separates payroll maker actions from checker actions", () => {
    const state = {
      kind: "success" as const,
      records: [
        adaptOpsRecord({
          id: "00000000-0000-4000-8000-000000000030",
          status: "SUBMITTED",
          netTotal: "12500.00",
          currency: "SAR",
        }),
      ],
    };
    const view = render(
      <OpsModulePage
        canManage
        locale="en"
        module={opsModules.payroll}
        state={state}
      />,
    );
    expect(screen.getByRole("button", { name: "calculate" })).toBeVisible();
    expect(screen.getByRole("button", { name: "submit" })).toBeVisible();
    expect(screen.queryByRole("button", { name: "approve" })).toBeNull();
    expect(screen.queryByRole("button", { name: "post" })).toBeNull();

    view.rerender(
      <OpsModulePage
        canApprove
        locale="en"
        module={opsModules.payroll}
        state={state}
      />,
    );
    expect(screen.getByRole("button", { name: "approve" })).toBeVisible();
    expect(screen.getByRole("button", { name: "post" })).toBeVisible();
    expect(screen.queryByRole("button", { name: "calculate" })).toBeNull();
    expect(screen.queryByRole("button", { name: "submit" })).toBeNull();
  });
});
