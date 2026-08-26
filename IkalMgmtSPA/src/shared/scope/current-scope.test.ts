import {
  extendedScopeQueryDimensions,
  grantedChildren,
  isGrantedScope,
  namedScopeSelection,
  scopeSelectionLabel,
  usableScopeName,
} from "./current-scope";
const grants = [
  { kind: "company", id: "c", label: "Ikal", parentId: null },
  { kind: "brand", id: "b1", label: "لقمة", parentId: "c" },
  { kind: "brand", id: "hidden", label: "Hidden", parentId: "other" },
] as const;
describe("server-granted scopes", () => {
  it("derives only granted children", () => {
    expect(grantedChildren(grants, "brand", "c").map(({ id }) => id)).toEqual([
      "b1",
    ]);
    expect(isGrantedScope(grants, "brand", "b1")).toBe(true);
    expect(isGrantedScope(grants, "brand", "unknown")).toBe(false);
  });
  it("adds every selected extended scope to query identity", () => {
    expect(
      extendedScopeQueryDimensions({
        company: null,
        legalEntity: null,
        brand: null,
        outlet: null,
        kitchen: null,
        department: { id: "department", label: "Department" },
        salesChannel: { id: "channel", label: "Channel" },
        self: { id: "self", label: "Self" },
      }),
    ).toEqual(["department", "channel", "self"]);
  });
  it("never treats an opaque UUID as a display name", () => {
    const companyId = "7b1f4c2e-3a91-4d55-9f0a-2c8b6d1e0a44";
    expect(usableScopeName(companyId)).toBeNull();
    expect(
      scopeSelectionLabel(
        namedScopeSelection(companyId, { en: companyId, ar: companyId }),
        "en",
        "company",
      ),
    ).toBe("Company");
    expect(
      scopeSelectionLabel(
        namedScopeSelection(companyId, { en: "Ikal", ar: "إيكال" }),
        "ar",
        "company",
      ),
    ).toBe("إيكال");
  });
});
