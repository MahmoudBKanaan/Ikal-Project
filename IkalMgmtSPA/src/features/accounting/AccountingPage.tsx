import { useState, type ChangeEvent, type SyntheticEvent } from "react";
import { SpaLink } from "@shared/ui/SpaLink";
import { formatCurrencyAmount } from "@shared/api/adapters/money";
import type { AccountingWorkspace, Journal, Period } from "./model";
import type { AccountDraft, JournalDraft, PeriodDraft } from "./api";
export type AccountingView =
  | "accounts"
  | "account-editor"
  | "periods"
  | "period-editor"
  | "journals"
  | "journal-editor"
  | "journal-detail"
  | "ledger"
  | "reconciliation";
const money = formatCurrencyAmount;
const nav = [
  [
    /finance\/accounting\/accounts/,
    "/finance/accounting/accounts",
    "Chart of accounts",
  ],
  [/finance\/accounting\/periods/, "/finance/accounting/periods", "Periods"],
  [/finance\/accounting\/journals/, "/finance/accounting/journals", "Journals"],
  [
    /finance\/accounting\/ledger/,
    "/finance/accounting/ledger",
    "General ledger",
  ],
  [
    /finance\/accounting\/reconciliation/,
    "/finance/accounting/reconciliation",
    "Source reconciliation",
  ],
] as const;
export function AccountingPage(p: {
  readonly locale: "ar" | "en";
  readonly view: AccountingView;
  readonly workspace: AccountingWorkspace;
  readonly legalEntityId: string;
  readonly busy: boolean;
  readonly error: string | null;
  readonly onCreateAccount: (v: AccountDraft) => void;
  readonly onCreatePeriod: (v: PeriodDraft) => void;
  readonly onCreateJournal: (v: JournalDraft) => void;
  readonly onClose: (v: Period) => void;
  readonly onReopen: (v: Period) => void;
  readonly onPost: (v: Journal) => void;
  readonly onReverse: (v: Journal) => void;
}) {
  return (
    <section>
      <header className="page-heading">
        <div>
          <p className="eyebrow">IFM-44</p>
          <h1>{p.locale === "ar" ? "المحاسبة" : "Accounting"}</h1>
          <p>
            {p.locale === "ar"
              ? "دليل الحسابات والفترات والقيود ودفتر الأستاذ من المصدر الرسمي."
              : "Chart of accounts, controlled periods, immutable journals, and authoritative ledger projections."}
          </p>
        </div>
      </header>
      <nav aria-label="Accounting sections" className="segmented-control">
        {nav.map(([, to, label]) => (
          <SpaLink key={to} href={to}>
            {label}
          </SpaLink>
        ))}
      </nav>
      {p.error && <p role="alert">{p.error}</p>}
      {p.view === "accounts" ? (
        <Accounts {...p} />
      ) : p.view === "account-editor" ? (
        <AccountEditor {...p} />
      ) : p.view === "periods" ? (
        <Periods {...p} />
      ) : p.view === "period-editor" ? (
        <PeriodEditor {...p} />
      ) : p.view === "journals" ? (
        <Journals {...p} />
      ) : p.view === "journal-editor" ? (
        <JournalEditor {...p} />
      ) : p.view === "journal-detail" ? (
        <JournalDetail {...p} />
      ) : p.view === "ledger" ? (
        <Ledger {...p} />
      ) : (
        <Reconciliation {...p} />
      )}
    </section>
  );
}
type Props = Parameters<typeof AccountingPage>[0];
function Empty({ children }: { children: string }) {
  return <p className="empty-state">{children}</p>;
}
function Accounts(p: Props) {
  return (
    <section aria-labelledby="accounts-title">
      <div className="section-heading">
        <h2 id="accounts-title">Chart of accounts</h2>
        <SpaLink href="/finance/accounting/accounts/new">
          Create account
        </SpaLink>
      </div>
      {p.workspace.accounts.length === 0 ? (
        <Empty>No accounts in this scope.</Empty>
      ) : (
        <table>
          <thead>
            <tr>
              <th>Code</th>
              <th>Name</th>
              <th>Type</th>
              <th>Status</th>
            </tr>
          </thead>
          <tbody>
            {p.workspace.accounts.map((a) => (
              <tr key={a.id}>
                <td>
                  <bdi>{a.code}</bdi>
                </td>
                <td>{p.locale === "ar" ? a.nameAr : a.nameEn}</td>
                <td>{a.accountType}</td>
                <td>{a.status}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}
function AccountEditor(p: Props) {
  const [value, setValue] = useState<AccountDraft>({
    legalEntityId: p.legalEntityId,
    parentAccountId: null,
    code: "",
    nameEn: "",
    nameAr: "",
    accountType: "ASSET",
    status: "ACTIVE",
  });
  const submit = (e: SyntheticEvent<HTMLFormElement>) => {
    e.preventDefault();
    p.onCreateAccount(value);
  };
  return (
    <section>
      <h2>Create chart account</h2>
      {!p.legalEntityId && (
        <p role="alert">Select a legal-entity scope first.</p>
      )}
      <form onSubmit={submit}>
        <label>
          Code
          <input
            required
            maxLength={100}
            value={value.code}
            onChange={(e) => {
              setValue({ ...value, code: e.target.value });
            }}
          />
        </label>
        <label>
          English name
          <input
            required
            value={value.nameEn}
            onChange={(e) => {
              setValue({ ...value, nameEn: e.target.value });
            }}
          />
        </label>
        <label>
          Arabic name
          <input
            required
            dir="rtl"
            value={value.nameAr}
            onChange={(e) => {
              setValue({ ...value, nameAr: e.target.value });
            }}
          />
        </label>
        <label>
          Parent account
          <select
            value={value.parentAccountId ?? ""}
            onChange={(e) => {
              setValue({ ...value, parentAccountId: e.target.value || null });
            }}
          >
            <option value="">Root</option>
            {p.workspace.accounts.map((a) => (
              <option key={a.id} value={a.id}>
                {a.code} — {a.nameEn}
              </option>
            ))}
          </select>
        </label>
        <label>
          Type
          <select
            value={value.accountType}
            onChange={(e) => {
              setValue({ ...value, accountType: e.target.value });
            }}
          >
            {["ASSET", "LIABILITY", "EQUITY", "REVENUE", "EXPENSE"].map((x) => (
              <option key={x}>{x}</option>
            ))}
          </select>
        </label>
        <button disabled={p.busy || !p.legalEntityId}>Create account</button>
      </form>
    </section>
  );
}
function Periods(p: Props) {
  return (
    <section>
      <div className="section-heading">
        <h2>Accounting periods</h2>
        <SpaLink href="/finance/accounting/periods/new">Create period</SpaLink>
      </div>
      {p.workspace.periods.length === 0 ? (
        <Empty>No periods in this scope.</Empty>
      ) : (
        <table>
          <thead>
            <tr>
              <th>Code</th>
              <th>Dates</th>
              <th>Status</th>
              <th>Action</th>
            </tr>
          </thead>
          <tbody>
            {p.workspace.periods.map((v) => (
              <tr key={v.id}>
                <td>
                  <bdi>{v.code}</bdi>
                </td>
                <td>
                  <time>{v.startDate}</time> – <time>{v.endDate}</time>
                </td>
                <td>{v.status}</td>
                <td>
                  {v.status === "OPEN" ? (
                    <button
                      disabled={p.busy}
                      onClick={() => {
                        p.onClose(v);
                      }}
                    >
                      Close
                    </button>
                  ) : (
                    <button
                      disabled={p.busy}
                      onClick={() => {
                        p.onReopen(v);
                      }}
                    >
                      Reopen
                    </button>
                  )}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}
function PeriodEditor(p: Props) {
  const [v, setV] = useState<PeriodDraft>({
    legalEntityId: p.legalEntityId,
    code: "",
    startDate: "",
    endDate: "",
  });
  return (
    <section>
      <h2>Create accounting period</h2>
      <form
        onSubmit={(e) => {
          e.preventDefault();
          p.onCreatePeriod(v);
        }}
      >
        <label>
          Code
          <input
            required
            value={v.code}
            onChange={(e) => {
              setV({ ...v, code: e.target.value });
            }}
          />
        </label>
        <label>
          Start date
          <input
            required
            type="date"
            value={v.startDate}
            onChange={(e) => {
              setV({ ...v, startDate: e.target.value });
            }}
          />
        </label>
        <label>
          End date
          <input
            required
            type="date"
            value={v.endDate}
            onChange={(e) => {
              setV({ ...v, endDate: e.target.value });
            }}
          />
        </label>
        <button disabled={p.busy || !p.legalEntityId}>Create period</button>
      </form>
    </section>
  );
}
function Journals(p: Props) {
  return (
    <section>
      <div className="section-heading">
        <h2>Journal entries</h2>
        <SpaLink href="/finance/accounting/journals/new">
          Create journal
        </SpaLink>
      </div>
      {p.workspace.journals.length === 0 ? (
        <Empty>No journals in this scope.</Empty>
      ) : (
        <table>
          <thead>
            <tr>
              <th>Entry</th>
              <th>Date</th>
              <th>Source</th>
              <th>Debit</th>
              <th>Status</th>
            </tr>
          </thead>
          <tbody>
            {p.workspace.journals.map((v) => (
              <tr key={v.id}>
                <td>
                  <SpaLink href={`/finance/accounting/journals/${v.id}`}>
                    <bdi>{v.entryNumber}</bdi>
                  </SpaLink>
                </td>
                <td>{v.entryDate}</td>
                <td>{v.sourceType}</td>
                <td>{money(v.totalDebit, v.currency, p.locale)}</td>
                <td>{v.status}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}
function JournalEditor(p: Props) {
  const active = p.workspace.accounts.filter((a) => a.status === "ACTIVE");
  const [v, setV] = useState({
    periodId: "",
    entryNumber: "",
    entryDate: "",
    currency: "SAR",
    sourceType: "MANUAL",
    reference: "",
    description: "",
    debitAccount: "",
    creditAccount: "",
    amount: "",
  });
  const submit = (e: SyntheticEvent<HTMLFormElement>) => {
    e.preventDefault();
    const body: JournalDraft = {
      legalEntityId: p.legalEntityId,
      periodId: v.periodId,
      entryNumber: v.entryNumber,
      entryDate: v.entryDate,
      currency: v.currency,
      sourceType: v.sourceType,
      sourceId: null,
      reference: v.reference || null,
      description: v.description,
      lines: [
        {
          accountId: v.debitAccount,
          description: v.description,
          debit: v.amount,
          credit: "0",
          dimensions: {},
        },
        {
          accountId: v.creditAccount,
          description: v.description,
          debit: "0",
          credit: v.amount,
          dimensions: {},
        },
      ],
    };
    p.onCreateJournal(body);
  };
  const field =
    (name: keyof typeof v) =>
    (e: ChangeEvent<HTMLInputElement | HTMLSelectElement>) => {
      setV({ ...v, [name]: e.target.value });
    };
  return (
    <section>
      <h2>Create balanced journal</h2>
      <p>
        Amounts remain decimal strings. The server validates both lines,
        currency, account scope, and exact debit-credit equality.
      </p>
      <form onSubmit={submit}>
        <label>
          Period
          <select required value={v.periodId} onChange={field("periodId")}>
            <option value="">Select</option>
            {p.workspace.periods
              .filter((x) => x.status === "OPEN")
              .map((x) => (
                <option key={x.id} value={x.id}>
                  {x.code}
                </option>
              ))}
          </select>
        </label>
        <label>
          Entry number
          <input
            required
            value={v.entryNumber}
            onChange={field("entryNumber")}
          />
        </label>
        <label>
          Entry date
          <input
            required
            type="date"
            value={v.entryDate}
            onChange={field("entryDate")}
          />
        </label>
        <label>
          Description
          <input
            required
            value={v.description}
            onChange={field("description")}
          />
        </label>
        <label>
          Reference
          <input value={v.reference} onChange={field("reference")} />
        </label>
        <label>
          Debit account
          <select
            required
            value={v.debitAccount}
            onChange={field("debitAccount")}
          >
            <option value="">Select</option>
            {active.map((a) => (
              <option key={a.id} value={a.id}>
                {a.code} — {a.nameEn}
              </option>
            ))}
          </select>
        </label>
        <label>
          Credit account
          <select
            required
            value={v.creditAccount}
            onChange={field("creditAccount")}
          >
            <option value="">Select</option>
            {active.map((a) => (
              <option key={a.id} value={a.id}>
                {a.code} — {a.nameEn}
              </option>
            ))}
          </select>
        </label>
        <label>
          Amount (SAR)
          <input
            required
            inputMode="decimal"
            pattern="[0-9]+(?:\.[0-9]{1,2})?"
            value={v.amount}
            onChange={field("amount")}
          />
        </label>
        <button disabled={p.busy || !p.legalEntityId}>
          Save draft journal
        </button>
      </form>
    </section>
  );
}
function JournalDetail(p: Props) {
  const v = p.workspace.selectedJournal;
  if (!v) return <Empty>Journal not found or inaccessible.</Empty>;
  return (
    <section>
      <h2>
        <bdi>{v.entryNumber}</bdi>
      </h2>
      <dl>
        <dt>Status</dt>
        <dd>{v.status}</dd>
        <dt>Source</dt>
        <dd>
          {v.sourceType} {v.sourceId && <bdi>{v.sourceId}</bdi>}
        </dd>
        <dt>Description</dt>
        <dd>{v.description}</dd>
        <dt>Totals</dt>
        <dd>
          {money(v.totalDebit, v.currency, p.locale)} debit /{" "}
          {money(v.totalCredit, v.currency, p.locale)} credit
        </dd>
      </dl>
      <table>
        <thead>
          <tr>
            <th>Line</th>
            <th>Account</th>
            <th>Debit</th>
            <th>Credit</th>
          </tr>
        </thead>
        <tbody>
          {v.lines.map((x) => (
            <tr key={x.id}>
              <td>{x.lineNumber}</td>
              <td>
                <bdi>
                  {p.workspace.accounts.find((a) => a.id === x.accountId)
                    ?.code ?? x.accountId}
                </bdi>
              </td>
              <td>{money(x.debit, x.currency, p.locale)}</td>
              <td>{money(x.credit, x.currency, p.locale)}</td>
            </tr>
          ))}
        </tbody>
      </table>
      {v.status === "DRAFT" && (
        <button
          disabled={p.busy}
          onClick={() => {
            p.onPost(v);
          }}
        >
          Post balanced journal
        </button>
      )}
      {v.status === "POSTED" && (
        <button
          disabled={p.busy}
          onClick={() => {
            p.onReverse(v);
          }}
        >
          Create reversal
        </button>
      )}
      {v.status === "REVERSED" && (
        <p>
          This entry remains immutable. Reversal journal:{" "}
          <bdi>{v.reversedByJournalId}</bdi>
        </p>
      )}
    </section>
  );
}
function Ledger(p: Props) {
  return (
    <section>
      <h2>General ledger</h2>
      <p>
        Only posted and reversal entries appear. Running balances are calculated
        by the database projection.
      </p>
      {p.workspace.ledger.length === 0 ? (
        <Empty>No posted ledger lines.</Empty>
      ) : (
        <table>
          <thead>
            <tr>
              <th>Date</th>
              <th>Entry</th>
              <th>Account</th>
              <th>Debit</th>
              <th>Credit</th>
              <th>Balance</th>
            </tr>
          </thead>
          <tbody>
            {p.workspace.ledger.map((v, i) => (
              <tr key={`${v.journalEntryId}-${v.accountId}-${i}`}>
                <td>{v.entryDate}</td>
                <td>
                  <SpaLink
                    href={`/finance/accounting/journals/${v.journalEntryId}`}
                  >
                    {v.entryNumber}
                  </SpaLink>
                </td>
                <td>
                  {v.accountCode} —{" "}
                  {p.locale === "ar" ? v.accountNameAr : v.accountNameEn}
                </td>
                <td>{money(v.debit, v.currency, p.locale)}</td>
                <td>{money(v.credit, v.currency, p.locale)}</td>
                <td>{money(v.runningBalance, v.currency, p.locale)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}
function Reconciliation(p: Props) {
  const missing = p.workspace.sourcePostings.filter(
    (v) =>
      v.reconciliationStatus !== "RECONCILED" &&
      v.reconciliationStatus !== "REVERSED",
  ).length;
  return (
    <section>
      <h2>Source-posting reconciliation</h2>
      <p role="status">
        {missing} source posting exception{missing === 1 ? "" : "s"}. Orders,
        payments, payroll runs, and goods receipts are compared by immutable
        source ID and exact amount.
      </p>
      {p.workspace.sourcePostings.length === 0 ? (
        <Empty>No posting-eligible sources.</Empty>
      ) : (
        <table>
          <thead>
            <tr>
              <th>Source</th>
              <th>Date</th>
              <th>Reference</th>
              <th>Amount</th>
              <th>Journal</th>
              <th>Result</th>
            </tr>
          </thead>
          <tbody>
            {p.workspace.sourcePostings.map((v) => (
              <tr key={`${v.sourceType}-${v.sourceId}`}>
                <td>{v.sourceType}</td>
                <td>{v.sourceDate}</td>
                <td>
                  <bdi>{v.sourceReference}</bdi>
                </td>
                <td>{money(v.sourceAmount, v.currency, p.locale)}</td>
                <td>
                  {v.journalId ? (
                    <SpaLink
                      href={`/finance/accounting/journals/${v.journalId}`}
                    >
                      <bdi>{v.journalId}</bdi>
                    </SpaLink>
                  ) : (
                    "—"
                  )}
                </td>
                <td>{v.reconciliationStatus}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}
export default AccountingPage;
