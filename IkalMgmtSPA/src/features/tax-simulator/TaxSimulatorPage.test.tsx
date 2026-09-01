import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it, vi } from "vitest";
import {
  adaptInvoice,
  adaptProfile,
  adaptReport,
  adaptSubmission,
  adaptTaxCode,
  type TaxWorkspace,
} from "./model";
import { TaxSimulatorPage, type TaxView } from "./TaxSimulatorPage";

const submission = adaptSubmission({
  id: "submission-1",
  invoiceId: "invoice-1",
  status: "REQUESTED",
  outcome: null,
  externalReference: "SIM-ZATCA-001",
  payloadSha256: "hash",
  attemptCount: 2,
  nextRetryAt: "2026-08-28T08:00:00Z",
  validationViolations: ["Buyer VAT number is missing"],
});

const workspace: TaxWorkspace = {
  invoices: [
    adaptInvoice({
      id: "invoice-1",
      orderId: "order-1",
      invoiceNumber: "SIM-SINV-2026-000001",
      issuedAt: "2026-08-27T08:00:00Z",
      taxExclusiveTotal: "100.0000",
      taxTotal: "15.0000",
      taxInclusiveTotal: "115.0000",
      currency: "SAR",
      simulation: true,
      status: "ISSUED",
    }),
  ],
  taxCodes: [
    adaptTaxCode({
      id: "code-1",
      legalEntityId: "legal-1",
      code: "VAT15",
      rate: "0.150000",
      taxType: "VAT",
      category: "S",
      validFrom: "2026-01-01",
      validTo: null,
      status: "ACTIVE",
    }),
  ],
  profiles: [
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
    }),
  ],
  reports: [
    adaptReport({
      id: "report-1",
      legalEntityId: "legal-1",
      periodStart: "2026-07-01",
      periodEnd: "2026-07-31",
      status: "GENERATED",
      outputVat: "15.0000",
      inputVat: "5.0000",
      netVat: "10.0000",
      generatedAt: "2026-08-01T08:00:00Z",
      finalizedAt: null,
    }),
  ],
  selectedSubmission: submission,
};

function renderPage(view: TaxView, locale: "ar" | "en" = "en") {
  render(
    <MemoryRouter initialEntries={["/finance/tax/invoices"]}>
      <TaxSimulatorPage
        busy={false}
        currentSubmission={view === "submission" ? submission : null}
        error={null}
        legalEntityId="legal-1"
        locale={locale}
        onFinalize={vi.fn()}
        onGenerate={vi.fn()}
        onOutcome={vi.fn()}
        onRetry={vi.fn()}
        onSaveCode={vi.fn()}
        onSaveProfile={vi.fn()}
        onSubmit={vi.fn()}
        onValidate={vi.fn()}
        view={view}
        workspace={workspace}
      />
    </MemoryRouter>,
  );
}

describe("Tax compliance simulator page", () => {
  it("renders the elevated workspace summary, navigation, and invoice actions", () => {
    renderPage("invoices");

    expect(
      screen.getByRole("heading", {
        name: "Tax compliance simulation center",
      }),
    ).toBeVisible();
    expect(screen.getByRole("note")).toHaveTextContent("Development only");
    expect(screen.getByRole("link", { name: /Tax invoices/u })).toHaveAttribute(
      "aria-current",
      "page",
    );
    expect(screen.getByText("SIM-SINV-2026-000001")).toBeVisible();
    expect(screen.getByRole("button", { name: "Validate" })).toBeVisible();
    expect(screen.getByRole("button", { name: "Simulate" })).toBeVisible();
  });

  it("renders submission detail as a spaced status and validation workspace", () => {
    renderPage("submission");

    expect(
      screen.getByRole("heading", { name: "ZATCA submission detail" }),
    ).toBeVisible();
    expect(screen.getByText("Buyer VAT number is missing")).toBeVisible();
    expect(screen.getByText("SIM-ZATCA-001")).toBeVisible();
    expect(
      screen.getByRole("link", { name: /Back to invoices/u }),
    ).toBeVisible();
    expect(screen.getByRole("button", { name: "Accepted" })).toBeVisible();
  });

  it("provides the same polished page hierarchy in Arabic", () => {
    renderPage("reports", "ar");

    expect(
      screen.getByRole("heading", { name: "مركز محاكاة الامتثال الضريبي" }),
    ).toBeVisible();
    expect(
      screen.getByRole("heading", { name: "تقارير ضريبة القيمة المضافة" }),
    ).toBeVisible();
  });
});
