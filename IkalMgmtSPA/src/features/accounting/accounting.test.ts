import { describe, expect, it } from "vitest";
import { accountingAdapters } from "./model";
describe("IFM-44 accounting adapters", () => {
  it("keeps authoritative decimal strings and reconciliation state", () => {
    const [value] = accountingAdapters.sourcePostings([
      {
        sourceType: "PAYROLL_RUN",
        sourceId: "00000000-0000-0000-0000-000000000001",
        legalEntityId: "00000000-0000-0000-0000-000000000002",
        sourceStatus: "POSTED",
        sourceReference: "PR-1",
        sourceAmount: "1234.5678",
        currency: "SAR",
        sourceDate: "2026-08-23",
        journalId: "00000000-0000-0000-0000-000000000003",
        journalStatus: "POSTED",
        totalDebit: "1234.5678",
        totalCredit: "1234.5678",
        reversedByJournalId: null,
        reconciliationStatus: "RECONCILED",
      },
    ]);
    expect(value?.sourceAmount).toBe("1234.5678");
    expect(value?.reconciliationStatus).toBe("RECONCILED");
  });
  it("rejects arbitrary transport JSON", () =>
    expect(() => accountingAdapters.accounts([{ id: 7 }])).toThrow());
});
