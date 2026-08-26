import {
  Permission,
  isPermissionCode,
  knownPermissionCodes,
  permission,
  permissions,
} from "./permission-catalogue";

describe("generated permission catalogue", () => {
  it("exposes typed constants for catalogue codes", () => {
    expect(Permission.CustomerRead).toBe("customer.read");
    expect(Permission.CustomerExport).toBe("customer.export");
    expect(permission("security.user.read")).toBe("security.user.read");
    expect(permissions("brand.read", "brand.manage")).toEqual([
      "brand.read",
      "brand.manage",
    ]);
  });

  it("fails closed for unknown and stale alias codes", () => {
    expect(isPermissionCode("crm.customer.export")).toBe(false);
    expect(isPermissionCode("crm.customer.read")).toBe(false);
    expect(isPermissionCode("crm.customer.sensitive.read")).toBe(false);
    expect(isPermissionCode("audit.security_event.read")).toBe(false);
    expect(isPermissionCode("data.export")).toBe(false);
    expect(isPermissionCode("invented.super.admin")).toBe(false);
    expect(() =>
      permission("invented.super.admin" as typeof Permission.BrandRead),
    ).toThrow(/fail closed/);
    expect(() => {
      // @ts-expect-error unknown permission codes are not PermissionCode
      permission("not.a.permission");
    }).toThrow(/fail closed/);
  });

  it("drops unknown session codes instead of granting them", () => {
    expect(
      knownPermissionCodes([
        " customer.read ",
        "crm.customer.export",
        "brand.read",
        "",
      ]),
    ).toEqual(["customer.read", "brand.read"]);
  });
});
