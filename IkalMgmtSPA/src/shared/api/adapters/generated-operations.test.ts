import {
  generatedOperation,
  generatedOperationDescriptor,
  generatedOperationPath,
} from "./generated-operations";

describe("generated operations adapter", () => {
  it("expands path parameters and query from the generated catalogue", () => {
    expect(generatedOperation("searchBrands").method).toBe("GET");
    expect(
      generatedOperationPath("searchBrands", {
        query: { ikalCompanyId: "company-1" },
      }),
    ).toBe("/api/v1/brands?ikalCompanyId=company-1");
    expect(
      generatedOperationPath("updateUser", { path: { userId: "user/id" } }),
    ).toBe("/api/v1/security/users/user%2Fid");
    expect(
      generatedOperationPath("activateRole", { path: { id: "role/id" } }),
    ).toBe("/api/v1/security/roles/role%2Fid/activate");
    expect(
      generatedOperationPath("getScope", { path: { id: "scope/id" } }),
    ).toBe("/api/v1/security/scopes/scope%2Fid");
    expect(
      generatedOperationPath("createDownloadUrl", {
        path: { complaintId: "c/id", attachmentId: "a/id" },
      }),
    ).toBe("/api/v1/complaints/c%2Fid/attachments/a%2Fid/download-url");
  });

  it("accepts URLSearchParams without duplicating the path template", () => {
    const query = new URLSearchParams({ q: "الرياض / Riyadh" });
    const path = generatedOperationPath("listAccessScopes", { query });
    const [pathname, search] = path.split("?");
    expect(pathname).toBe(generatedOperation("listAccessScopes").path);
    expect(new URLSearchParams(search ?? "").get("q")).toBe("الرياض / Riyadh");
  });

  it("describes method and template for documentation surfaces", () => {
    expect(generatedOperationDescriptor("getEmployee")).toBe(
      "GET /api/v1/hr/employees/{id}",
    );
    expect(generatedOperationDescriptor("logout_1")).toBe(
      "POST /api/v1/auth/logout",
    );
  });

  it("rejects missing path parameters", () => {
    expect(() => generatedOperationPath("getBrand")).toThrow(
      /Missing path parameter "id"/,
    );
  });
});
