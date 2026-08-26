import { useState, type FormEvent } from "react";
import { SpaLink } from "@shared/ui/SpaLink";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import type { TaxWorkspace, VatReport, ZatcaSubmission } from "./model";
import type { TaxCodeDraft, ProfileDraft, ReportDraft } from "./api";
export type TaxView =
  "codes" | "profiles" | "reports" | "invoices" | "submission";
type Props = {
  readonly locale: "ar" | "en";
  readonly view: TaxView;
  readonly workspace: TaxWorkspace;
  readonly legalEntityId: string;
  readonly busy: boolean;
  readonly error: string | null;
  readonly currentSubmission: ZatcaSubmission | null;
  readonly onSaveCode: (id: string | null, v: TaxCodeDraft) => void;
  readonly onSaveProfile: (id: string, v: ProfileDraft) => void;
  readonly onGenerate: (v: ReportDraft) => void;
  readonly onFinalize: (v: VatReport) => void;
  readonly onValidate: (id: string) => void;
  readonly onSubmit: (id: string) => void;
  readonly onOutcome: (id: string, outcome: string) => void;
  readonly onRetry: (id: string) => void;
};
const cash = (v: string) => `${v} SAR`;
export function TaxSimulatorPage(p: Props) {
  const ar = p.locale === "ar";
  return (
    <main>
      <h1>
        {ar
          ? "محاكاة الضريبة وهيئة الزكاة والضريبة والجمارك"
          : "Tax and ZATCA simulator"}
      </h1>
      <aside role="note">
        <strong>{ar ? "للتطوير فقط" : "Development only"}</strong>
        <p>
          {ar
            ? "هذه المحاكاة ليست إقراراً ضريبياً أو اعتماد امتثال ولا ترسل أي بيانات إلى الهيئة."
            : "This simulator is not a statutory VAT filing or production compliance certification, and sends no data to ZATCA."}
        </p>
      </aside>
      <nav aria-label="Tax simulator sections">
        <SpaLink to="/finance/tax/codes">Tax codes</SpaLink> ·{" "}
        <SpaLink to="/finance/tax/profiles">ZATCA profile</SpaLink> ·{" "}
        <SpaLink to="/finance/tax/reports">VAT reports</SpaLink> ·{" "}
        <SpaLink to="/finance/tax/invoices">Invoices</SpaLink>
      </nav>
      {p.error && <p role="alert">{p.error}</p>}
      {p.view === "codes" ? (
        <Codes {...p} />
      ) : p.view === "profiles" ? (
        <Profiles {...p} />
      ) : p.view === "reports" ? (
        <Reports {...p} />
      ) : p.view === "submission" ? (
        <Submission {...p} />
      ) : (
        <Invoices {...p} />
      )}
    </main>
  );
}
function Codes(p: Props) {
  const first = p.workspace.taxCodes[0];
  const [editing, setEditing] = useState<string | null>(null);
  const selected = p.workspace.taxCodes.find((v) => v.id === editing);
  const [v, setV] = useState<TaxCodeDraft>({
    legalEntityId: p.legalEntityId,
    code: "",
    rate: "0.150000",
    taxType: "VAT",
    category: "S",
    validFrom: new Date().toISOString().slice(0, 10),
    validTo: null,
    status: "ACTIVE",
  });
  const edit = (id: string) => {
    const x = p.workspace.taxCodes.find((c) => c.id === id);
    if (x) {
      setEditing(id);
      setV({ ...x });
    }
  };
  return (
    <section>
      <h2>Tax codes</h2>
      <table>
        <thead>
          <tr>
            <th>Code</th>
            <th>Rate</th>
            <th>Type/category</th>
            <th>Validity</th>
            <th>Status</th>
            <th>Action</th>
          </tr>
        </thead>
        <tbody>
          {p.workspace.taxCodes.map((x) => (
            <tr key={x.id}>
              <td>{x.code}</td>
              <td>{x.rate}</td>
              <td>
                {x.taxType}/{x.category}
              </td>
              <td>
                {x.validFrom} – {x.validTo ?? "open"}
              </td>
              <td>{x.status}</td>
              <td>
                <button onClick={() => edit(x.id)}>Edit</button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
      <h3>{editing ? "Update tax code" : "Create tax code"}</h3>
      <form
        onSubmit={(e) => {
          e.preventDefault();
          p.onSaveCode(editing, v);
        }}
      >
        <label>
          Code
          <input
            required
            disabled={editing !== null}
            value={v.code}
            onChange={(e) => setV({ ...v, code: e.target.value })}
          />
        </label>
        <label>
          Rate as decimal
          <input
            required
            inputMode="decimal"
            value={v.rate}
            onChange={(e) => setV({ ...v, rate: e.target.value })}
          />
        </label>
        <label>
          Tax type
          <select
            value={v.taxType}
            onChange={(e) => setV({ ...v, taxType: e.target.value })}
          >
            {["VAT", "EXEMPT", "ZERO_RATED", "OUT_OF_SCOPE"].map((x) => (
              <option key={x}>{x}</option>
            ))}
          </select>
        </label>
        <label>
          Category
          <select
            value={v.category}
            onChange={(e) => setV({ ...v, category: e.target.value })}
          >
            {["S", "Z", "E", "O"].map((x) => (
              <option key={x}>{x}</option>
            ))}
          </select>
        </label>
        <label>
          Valid from
          <input
            type="date"
            required
            value={v.validFrom}
            onChange={(e) => setV({ ...v, validFrom: e.target.value })}
          />
        </label>
        <label>
          Valid to
          <input
            type="date"
            value={v.validTo ?? ""}
            onChange={(e) => setV({ ...v, validTo: e.target.value || null })}
          />
        </label>
        <label>
          Status
          <select
            value={v.status}
            onChange={(e) => setV({ ...v, status: e.target.value })}
          >
            <option>ACTIVE</option>
            <option>INACTIVE</option>
          </select>
        </label>
        <button disabled={p.busy}>{editing ? "Update" : "Create"}</button>
        {editing && (
          <button type="button" onClick={() => setEditing(null)}>
            Cancel
          </button>
        )}
      </form>
    </section>
  );
}
function Profiles(p: Props) {
  const profile = p.workspace.profiles[0];
  const [v, setV] = useState<ProfileDraft>({
    environment: profile?.environment ?? "SIMULATION",
    status: profile?.status ?? "ACTIVE",
    simulation: true,
    clearanceEnabled: profile?.clearanceEnabled ?? true,
    reportingEnabled: profile?.reportingEnabled ?? true,
  });
  if (!profile)
    return (
      <section>
        <h2>ZATCA profile</h2>
        <p role="status">
          No backend-seeded profile exists for this legal entity.
        </p>
      </section>
    );
  return (
    <section>
      <h2>Non-secret ZATCA profile</h2>
      <p>{profile.disclaimer}</p>
      <p>
        Credential reference: <bdi>{profile.credentialReference}</bdi>{" "}
        (read-only reference; no secret is exposed)
      </p>
      <form
        onSubmit={(e) => {
          e.preventDefault();
          p.onSaveProfile(profile.id, v);
        }}
      >
        <label>
          Environment
          <select
            value={v.environment}
            onChange={(e) => setV({ ...v, environment: e.target.value })}
          >
            <option>SIMULATION</option>
            <option>SANDBOX</option>
          </select>
        </label>
        <label>
          Status
          <select
            value={v.status}
            onChange={(e) => setV({ ...v, status: e.target.value })}
          >
            <option>ACTIVE</option>
            <option>INACTIVE</option>
            <option>PENDING</option>
          </select>
        </label>
        <label>
          <input
            type="checkbox"
            checked={v.simulation}
            onChange={(e) => setV({ ...v, simulation: e.target.checked })}
          />{" "}
          Simulation mode
        </label>
        <label>
          <input
            type="checkbox"
            checked={v.clearanceEnabled}
            onChange={(e) => setV({ ...v, clearanceEnabled: e.target.checked })}
          />{" "}
          Clearance interface
        </label>
        <label>
          <input
            type="checkbox"
            checked={v.reportingEnabled}
            onChange={(e) => setV({ ...v, reportingEnabled: e.target.checked })}
          />{" "}
          Reporting interface
        </label>
        <button disabled={p.busy}>Save non-secret configuration</button>
      </form>
    </section>
  );
}
function Reports(p: Props) {
  const [v, setV] = useState<ReportDraft>({
    legalEntityId: p.legalEntityId,
    periodStart: "",
    periodEnd: "",
  });
  return (
    <section>
      <h2>VAT reports</h2>
      <form
        onSubmit={(e) => {
          e.preventDefault();
          p.onGenerate(v);
        }}
      >
        <label>
          Period start
          <input
            required
            type="date"
            value={v.periodStart}
            onChange={(e) => setV({ ...v, periodStart: e.target.value })}
          />
        </label>
        <label>
          Period end
          <input
            required
            type="date"
            value={v.periodEnd}
            onChange={(e) => setV({ ...v, periodEnd: e.target.value })}
          />
        </label>
        <button disabled={p.busy}>
          Generate from authoritative invoices and goods receipts
        </button>
      </form>
      <table>
        <thead>
          <tr>
            <th>Period</th>
            <th>Output VAT</th>
            <th>Input VAT</th>
            <th>Net VAT</th>
            <th>Status</th>
            <th>Action</th>
          </tr>
        </thead>
        <tbody>
          {p.workspace.reports.map((x) => (
            <tr key={x.id}>
              <td>
                {x.periodStart} – {x.periodEnd}
              </td>
              <td>{cash(x.outputVat)}</td>
              <td>{cash(x.inputVat)}</td>
              <td>{cash(x.netVat)}</td>
              <td>{x.status}</td>
              <td>
                {x.status === "GENERATED" && (
                  <button disabled={p.busy} onClick={() => p.onFinalize(x)}>
                    Finalize
                  </button>
                )}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </section>
  );
}
function Invoices(p: Props) {
  return (
    <section>
      <h2>Tax invoices</h2>
      <table>
        <thead>
          <tr>
            <th>Invoice</th>
            <th>Issued</th>
            <th>Tax exclusive</th>
            <th>VAT</th>
            <th>Total</th>
            <th>Actions</th>
          </tr>
        </thead>
        <tbody>
          {p.workspace.invoices.map((x) => (
            <tr key={x.id}>
              <td>
                <bdi>{x.invoiceNumber}</bdi>
                {x.simulation && " · SIMULATION"}
              </td>
              <td>{x.issuedAt}</td>
              <td>{cash(x.taxExclusiveTotal)}</td>
              <td>{cash(x.taxTotal)}</td>
              <td>{cash(x.taxInclusiveTotal)}</td>
              <td>
                <button disabled={p.busy} onClick={() => p.onValidate(x.id)}>
                  Validate
                </button>
                <button disabled={p.busy} onClick={() => p.onSubmit(x.id)}>
                  Submit
                </button>
                <a
                  href={generatedOperationPath("invoicePdf", {
                    path: { invoiceId: x.id },
                  })}
                >
                  PDF
                </a>
                <a
                  href={generatedOperationPath("invoiceXml", {
                    path: { invoiceId: x.id },
                  })}
                >
                  XML
                </a>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
      {p.currentSubmission && <Submission {...p} />}
    </section>
  );
}
function Submission(p: Props) {
  const s = p.currentSubmission;
  if (!s)
    return (
      <section>
        <h2>Submission result</h2>
        <p>No submission selected.</p>
      </section>
    );
  return (
    <section aria-labelledby="submission-title">
      <h2 id="submission-title">Submission result</h2>
      <dl>
        <dt>Status</dt>
        <dd>{s.status}</dd>
        <dt>Outcome</dt>
        <dd>{s.outcome ?? "Pending simulator result"}</dd>
        <dt>Attempts</dt>
        <dd>{s.attemptCount}</dd>
        <dt>Next retry</dt>
        <dd>{s.nextRetryAt ?? "—"}</dd>
        <dt>External reference</dt>
        <dd>
          <bdi>{s.externalReference ?? "—"}</bdi>
        </dd>
      </dl>
      {s.validationViolations.length > 0 && (
        <ul>
          {s.validationViolations.map((x) => (
            <li key={x}>{x}</li>
          ))}
        </ul>
      )}
      {s.id && s.status === "REQUESTED" && (
        <div>
          <h3>DEV_SUPER_ADMIN outcome controls</h3>
          {["accepted", "rejected", "delay", "timeout"].map((x) => (
            <button
              disabled={p.busy}
              key={x}
              onClick={() => p.onOutcome(s.id!, x)}
            >
              {x}
            </button>
          ))}
        </div>
      )}
      {s.id && (s.status === "RETRYABLE_FAILURE" || s.status === "TIMEOUT") && (
        <button disabled={p.busy} onClick={() => p.onRetry(s.id!)}>
          Retry submission
        </button>
      )}
    </section>
  );
}
export default TaxSimulatorPage;
