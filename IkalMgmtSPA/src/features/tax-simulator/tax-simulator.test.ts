import { describe, expect, it } from "vitest";
import { adaptInvoice, adaptProfile } from "./model";

describe("tax simulator adapters", () => {
  it("marks development invoices as simulated", () => {
    expect(
      adaptInvoice({
        id: "1",
        orderId: "order-1",
        invoiceNumber: "SIM-SINV-2026-000001",
        issuedAt: "2026-08-20T00:00:00Z",
        simulation: true,
        taxExclusiveTotal: "40.00",
        taxTotal: "6.00",
        taxInclusiveTotal: "46.00",
        currency: "SAR",
        status: "ISSUED",
      }).simulation,
    ).toBe(true);
    expect(
      adaptProfile({
        id: "profile-1",
        legalEntityId: "legal-1",
        environment: "SIMULATION",
        credentialReference: "dev-reference",
        simulation: true,
        productionApproved: false,
        clearanceEnabled: true,
        reportingEnabled: true,
        status: "ACTIVE",
        disclaimer: "DEVELOPMENT SIMULATION ONLY",
      }).productionApproved,
    ).toBe(false);
    expect(() =>
      adaptInvoice({
        id: "1",
        orderId: "order-1",
        invoiceNumber: "INV-1",
        issuedAt: "2026-08-20T00:00:00Z",
        taxExclusiveTotal: "40.00",
        taxTotal: "6.00",
        taxInclusiveTotal: 46,
        currency: "SAR",
        status: "ISSUED",
      }),
    ).toThrow("decimal string");
  });
});
