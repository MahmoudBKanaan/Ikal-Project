import { describe, expect, it } from "vitest";
import {
  generatedOperation,
  generatedOperationPath,
} from "@shared/api/adapters/generated-operations";
import { adaptDepartment, adaptCostCentre } from "./model";

const id = "00000000-0000-4000-8000-000000000001";

describe("Organization canonical contracts", () => {
  it("uses exact KB department and cost-centre operations", () => {
    expect(generatedOperation("getDepartments").path).toContain(
      "organization/departments",
    );
    expect(
      generatedOperationPath("activateDepartment", { path: { id } }),
    ).toContain("/activate");
    expect(generatedOperation("getCostCentres").path).toContain(
      "organization/cost-centres",
    );
    expect(
      generatedOperationPath("deactivateCostCentre", { path: { id } }),
    ).toContain("/deactivate");
  });

  it("adapts bilingual department and cost-centre projections", () => {
    expect(
      adaptDepartment({
        id,
        ikalCompanyId: id,
        legalEntityId: id,
        brandId: id,
        parentId: null,
        code: "ops",
        nameEn: "Operations",
        nameAr: "العمليات",
        status: "ACTIVE",
      }),
    ).toMatchObject({
      code: "ops",
      kind: "department",
      status: "ACTIVE",
      name: { en: "Operations", ar: "العمليات" },
    });
    expect(
      adaptCostCentre({
        id,
        ikalCompanyId: id,
        legalEntityId: id,
        brandId: id,
        code: "hr",
        nameEn: "HR",
        nameAr: "الموارد",
        status: "INACTIVE",
      }),
    ).toMatchObject({ kind: "cost-centre", status: "INACTIVE" });
  });
});
