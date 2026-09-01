import { describe, expect, it } from "vitest";
import {
  hasArabicOperationalLabel,
  operationalValueLabel,
} from "./operational-value-label";

describe("operational value localization", () => {
  it("localizes controlled values only in Arabic mode", () => {
    expect(operationalValueLabel("UNDER_REVIEW", "ar")).toBe("قيد المراجعة");
    expect(operationalValueLabel("UNDER_REVIEW", "en")).toBe("UNDER_REVIEW");
    expect(operationalValueLabel("ACTIVE", true)).toBe("نشط");
  });

  it("preserves the exact source value and safely exposes unknown codes", () => {
    const backendValue = "FUTURE_BACKEND_STATE";
    expect(operationalValueLabel(backendValue, "ar")).toBe(backendValue);
    expect(backendValue).toBe("FUTURE_BACKEND_STATE");
    expect(hasArabicOperationalLabel(backendValue)).toBe(false);
  });

  it("localizes known audit and security codes without mutating their identities", () => {
    const auditAction = "structural.action";
    const securityEvent = "REVOKED_SESSION_USE";

    expect(operationalValueLabel(auditAction, "ar")).toBe("إجراء هيكلي");
    expect(operationalValueLabel(securityEvent, "ar")).toBe(
      "استخدام جلسة ملغاة",
    );
    expect(auditAction).toBe("structural.action");
    expect(securityEvent).toBe("REVOKED_SESSION_USE");
  });

  it.each([
    "ACTIVE",
    "INACTIVE",
    "DRAFT",
    "PUBLISHED",
    "UNDER_REVIEW",
    "OUT_FOR_DELIVERY",
    "ANNUAL_LEAVE",
    "CRITICAL",
    "COMPANY",
    "LEGAL_ENTITY",
    "OUTLET",
    "KITCHEN",
  ])("covers the shared controlled value %s", (value) => {
    expect(hasArabicOperationalLabel(value)).toBe(true);
    expect(operationalValueLabel(value, "ar")).toMatch(/[\u0600-\u06ff]/u);
  });
});
