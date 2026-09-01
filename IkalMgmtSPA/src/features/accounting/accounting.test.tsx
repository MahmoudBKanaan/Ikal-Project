import { fireEvent, render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it, vi } from "vitest";
import { AccountingPage, type AccountingView } from "./AccountingPage";
import { accountingAdapters, type AccountingWorkspace } from "./model";
describe("IFM-44 accounting adapters", () => {
  it("accepts paginated search envelopes returned by the accounting API", () => {
    expect(accountingAdapters.accounts({ content: [] })).toEqual([]);
    expect(accountingAdapters.periods({ content: [] })).toEqual([]);
    expect(accountingAdapters.journals({ content: [] })).toEqual([]);
    expect(accountingAdapters.ledger({ content: [] })).toEqual([]);
    expect(accountingAdapters.sourcePostings({ content: [] })).toEqual([]);
  });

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
  it("rejects arbitrary transport JSON", () => {
    expect(() => accountingAdapters.accounts([{ id: 7 }])).toThrow();
  });

  it("exercises every accounting workspace and mutation boundary", () => {
    const accounts = accountingAdapters.accounts([
      {
        id: "cash",
        legalEntityId: "le-1",
        parentAccountId: null,
        code: "1000",
        nameEn: "Cash",
        nameAr: "النقد",
        accountType: "ASSET",
        status: "ACTIVE",
      },
      {
        id: "revenue",
        legalEntityId: "le-1",
        parentAccountId: "cash",
        code: "4000",
        nameEn: "Revenue",
        nameAr: "الإيراد",
        accountType: "REVENUE",
        status: "INACTIVE",
      },
    ]);
    const periods = accountingAdapters.periods([
      {
        id: "open-period",
        legalEntityId: "le-1",
        code: "2026-09",
        startDate: "2026-09-01",
        endDate: "2026-09-30",
        status: "OPEN",
        closedAt: null,
        reopenReason: null,
      },
      {
        id: "closed-period",
        legalEntityId: "le-1",
        code: "2026-08",
        startDate: "2026-08-01",
        endDate: "2026-08-31",
        status: "CLOSED",
        closedAt: "2026-09-01T00:00:00Z",
        reopenReason: "Correction",
      },
    ]);
    const journals = accountingAdapters.journals([
      journalFixture("draft", "DRAFT"),
      journalFixture("posted", "POSTED"),
      journalFixture("reversed", "REVERSED"),
    ]);
    const workspace: AccountingWorkspace = {
      accounts,
      periods,
      journals,
      selectedJournal: journals[0] ?? null,
      ledger: accountingAdapters.ledger([
        {
          journalEntryId: "posted",
          entryNumber: "JE-posted",
          entryDate: "2026-09-01",
          accountId: "cash",
          accountCode: "1000",
          accountNameEn: "Cash",
          accountNameAr: "النقد",
          debit: "25.00",
          credit: "0",
          currency: "SAR",
          runningBalance: "25.00",
        },
      ]),
      sourcePostings: accountingAdapters.sourcePostings([
        {
          sourceType: "ORDER",
          sourceId: "order-1",
          legalEntityId: "le-1",
          sourceStatus: "PAID",
          sourceReference: "ORD-1",
          sourceAmount: "25.00",
          currency: "SAR",
          sourceDate: "2026-09-01",
          journalId: null,
          journalStatus: null,
          totalDebit: null,
          totalCredit: null,
          reversedByJournalId: null,
          reconciliationStatus: "MISSING",
        },
      ]),
    };
    const actions = {
      onCreateAccount: vi.fn(),
      onCreatePeriod: vi.fn(),
      onCreateJournal: vi.fn(),
      onClose: vi.fn(),
      onReopen: vi.fn(),
      onPost: vi.fn(),
      onReverse: vi.fn(),
    };
    const renderView = (
      view: AccountingView,
      selectedJournal = workspace.selectedJournal,
      locale: "ar" | "en" = "en",
    ) =>
      render(
        <MemoryRouter>
          <AccountingPage
            locale={locale}
            view={view}
            workspace={{ ...workspace, selectedJournal }}
            legalEntityId="le-1"
            busy={false}
            error={view === "accounts" ? "Recoverable warning" : null}
            {...actions}
          />
        </MemoryRouter>,
      );

    let view = renderView("accounts");
    expect(screen.getByRole("alert")).toHaveTextContent("Recoverable warning");
    expect(screen.getByText("Cash")).toBeInTheDocument();
    view.unmount();

    view = renderView("account-editor");
    fireEvent.change(screen.getByLabelText("Code"), {
      target: { value: "1100" },
    });
    fireEvent.change(screen.getByLabelText("English name"), {
      target: { value: "Bank" },
    });
    fireEvent.change(screen.getByLabelText("Arabic name"), {
      target: { value: "البنك" },
    });
    fireEvent.change(screen.getByLabelText("Parent account"), {
      target: { value: "cash" },
    });
    fireEvent.change(screen.getByLabelText("Type"), {
      target: { value: "LIABILITY" },
    });
    fireEvent.submit(
      screen.getByRole("button", { name: "Create account" }).closest("form")!,
    );
    expect(actions.onCreateAccount).toHaveBeenCalledWith(
      expect.objectContaining({ code: "1100", parentAccountId: "cash" }),
    );
    view.unmount();

    view = renderView("periods");
    fireEvent.click(screen.getByRole("button", { name: "Close" }));
    fireEvent.click(screen.getByRole("button", { name: "Reopen" }));
    expect(actions.onClose).toHaveBeenCalledWith(periods[0]);
    expect(actions.onReopen).toHaveBeenCalledWith(periods[1]);
    view.unmount();

    view = renderView("period-editor");
    fireEvent.change(screen.getByLabelText("Code"), {
      target: { value: "2026-10" },
    });
    fireEvent.change(screen.getByLabelText("Start date"), {
      target: { value: "2026-10-01" },
    });
    fireEvent.change(screen.getByLabelText("End date"), {
      target: { value: "2026-10-31" },
    });
    fireEvent.submit(
      screen.getByRole("button", { name: "Create period" }).closest("form")!,
    );
    expect(actions.onCreatePeriod).toHaveBeenCalledWith(
      expect.objectContaining({ code: "2026-10" }),
    );
    view.unmount();

    view = renderView("journals");
    expect(screen.getByText("JE-posted")).toBeInTheDocument();
    view.unmount();

    view = renderView("journal-editor");
    for (const [label, value] of [
      ["Period", "open-period"],
      ["Entry number", "JE-4"],
      ["Entry date", "2026-09-02"],
      ["Description", "Manual adjustment"],
      ["Reference", "REF-4"],
      ["Debit account", "cash"],
      ["Credit account", "cash"],
      ["Amount (SAR)", "12.50"],
    ] as const)
      fireEvent.change(screen.getByLabelText(label), { target: { value } });
    fireEvent.submit(
      screen
        .getByRole("button", { name: "Save draft journal" })
        .closest("form")!,
    );
    expect(actions.onCreateJournal).toHaveBeenCalledWith(
      expect.objectContaining({ entryNumber: "JE-4", reference: "REF-4" }),
    );
    view.unmount();

    view = renderView("journal-detail", journals[0] ?? null);
    fireEvent.click(
      screen.getByRole("button", { name: "Post balanced journal" }),
    );
    expect(actions.onPost).toHaveBeenCalledWith(journals[0]);
    view.unmount();
    view = renderView("journal-detail", journals[1] ?? null);
    fireEvent.click(screen.getByRole("button", { name: "Create reversal" }));
    expect(actions.onReverse).toHaveBeenCalledWith(journals[1]);
    view.unmount();
    view = renderView("journal-detail", journals[2] ?? null);
    expect(screen.getByText(/Reversal journal/)).toBeInTheDocument();
    view.unmount();
    view = renderView("journal-detail", null);
    expect(screen.getByText(/not found/)).toBeInTheDocument();
    view.unmount();

    view = renderView("ledger");
    expect(
      screen.getByRole("heading", { name: "General ledger" }),
    ).toBeInTheDocument();
    view.unmount();
    view = renderView("reconciliation");
    expect(screen.getByRole("status")).toHaveTextContent(
      "1 source posting exception",
    );
    view.unmount();

    for (const arabicView of [
      "accounts",
      "account-editor",
      "periods",
      "period-editor",
      "journals",
      "journal-editor",
      "journal-detail",
      "ledger",
      "reconciliation",
    ] as const) {
      view = renderView(arabicView, workspace.selectedJournal, "ar");
      expect(
        screen.getByRole("heading", { name: "المحاسبة" }),
      ).toBeInTheDocument();
      view.unmount();
    }
  });
});

function journalFixture(id: string, status: "DRAFT" | "POSTED" | "REVERSED") {
  return {
    id,
    legalEntityId: "le-1",
    periodId: "open-period",
    entryNumber: `JE-${id}`,
    entryDate: "2026-09-01",
    currency: "SAR",
    sourceType: "MANUAL",
    sourceId: id === "posted" ? "source-1" : null,
    reference: null,
    description: "Adjustment",
    status,
    totalDebit: "25.00",
    totalCredit: "25.00",
    reversalOfJournalId: null,
    reversedByJournalId: status === "REVERSED" ? "reverse-1" : null,
    reversalReason: null,
    lines: [
      {
        id: `${id}-line`,
        lineNumber: 1,
        accountId: "cash",
        description: null,
        debit: "25.00",
        credit: "0",
        currency: "SAR",
      },
    ],
  };
}
