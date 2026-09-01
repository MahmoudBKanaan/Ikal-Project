import { Permission } from "@shared/permissions/permission-catalogue";
import { describe, expect, it } from "vitest";
import type { PermissionCatalogueItem } from "./model";
import {
  arabicDomainLabel,
  arabicPermissionDescription,
  arabicResourceLabel,
} from "./permission-localization";

function catalogueItem(code: string): PermissionCatalogueItem {
  const segments = code.split(".");
  const domain = segments[0] ?? "system";
  const action = segments.at(-1) ?? "access";
  const resource =
    segments.length > 2 ? segments.slice(1, -1).join("_") : domain;
  return {
    id: "00000000-0000-4000-8000-000000000001",
    code,
    domain,
    resource,
    action,
    description: { en: code, ar: null },
  };
}

describe("Arabic permission catalogue localization", () => {
  it("provides Arabic display text for every generated permission code", () => {
    const generatedPermissionCodes = Object.values(Permission);
    expect(generatedPermissionCodes).not.toHaveLength(0);

    for (const code of generatedPermissionCodes) {
      const permission = catalogueItem(code);
      const description = arabicPermissionDescription(permission);
      expect(description, code).toMatch(/[\u0600-\u06ff]/u);
      expect(description.trim(), code).not.toBe("");
      if (code !== "ikal.ceo" && code !== "system.admin") {
        expect(description, code).not.toMatch(/^استخدام /u);
      }
      if (code.split(".").length > 2) {
        expect(arabicResourceLabel(permission.resource), code).not.toBe(
          "المورد التشغيلي",
        );
      }
    }
  });

  it("uses curated backend Arabic metadata when it is available", () => {
    const permission = catalogueItem("security.role.manage");

    expect(
      arabicPermissionDescription({
        ...permission,
        description: { ...permission.description, ar: "ترجمة معتمدة" },
      }),
    ).toBe("ترجمة معتمدة");
  });

  it("localizes domain and resource presentation without translating identifiers", () => {
    expect(arabicDomainLabel("security")).toBe("الأمان والصلاحيات");
    expect(arabicResourceLabel("role")).toBe("الأدوار");

    const permission = catalogueItem("security.role.manage");
    expect(permission.code).toBe("security.role.manage");
    expect(permission.domain).toBe("security");
    expect(permission.resource).toBe("role");
    expect(permission.action).toBe("manage");
  });
});
