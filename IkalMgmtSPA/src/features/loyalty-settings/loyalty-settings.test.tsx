import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import type { CurrentScope } from "@shared/scope/current-scope";
import { LoyaltySettingsPage } from "./LoyaltySettingsPage";
import { adaptLoyaltyAccount, adaptWalletAccount } from "./model";
import { buildRuleBody } from "./rule-write";

const action = () => Promise.resolve();
describe("IFM-13 loyalty and wallet", () => {
  it("adapts append-only ledgers and reconciliation without floating-point conversion", () => {
    const loyalty = adaptLoyaltyAccount({
      accountId: "a",
      customerId: "c",
      pointsBalance: 65,
      lifetimePointsEarned: 110,
      lifetimePointsRedeemed: 30,
      nextTierPoints: 100,
      reconciled: true,
      ledger: [
        {
          id: "l",
          transactionType: "REFUND",
          points: 10,
          sourceType: "ORDER",
          sourceId: "o",
          reason: "refund",
          auditReference: "audit-1",
          occurredAt: "2026-08-22T00:00:00Z",
        },
      ],
    });
    const wallet = adaptWalletAccount({
      accountId: "w",
      customerId: "c",
      currency: "SAR",
      balance: "125.2500",
      reconciled: true,
      ledger: [
        {
          id: "x",
          transactionType: "MANUAL_ADJUSTMENT",
          amount: "125.2500",
          currency: "SAR",
          sourceType: "SUPPORT",
          sourceId: "case-1",
          reason: "approved",
          auditReference: "audit-2",
          occurredAt: "2026-08-22T00:00:00Z",
        },
      ],
    });
    expect(loyalty.pointsBalance).toBe(65);
    expect(wallet.balance).toBe("125.2500");
    expect(wallet.reconciled).toBe(true);
  });
  it("renders dedicated rule, tier, adjustment and ledger interfaces", () => {
    render(
      <LoyaltySettingsPage
        locale="en"
        state="success"
        selectedCustomerId="c"
        canManage
        canAdjustPoints
        canAdjustWallet
        onSearch={vi.fn()}
        onSelectCustomer={vi.fn()}
        onCreateRule={action}
        onCreateTier={action}
        onTransitionRule={action}
        onAdjustPoints={action}
        onAdjustWallet={action}
        onRunExpiry={action}
        data={{
          rules: [],
          tiers: [],
          customers: [
            {
              id: "c",
              displayName: "Customer",
              maskedPhone: "******1234",
              status: "ACTIVE",
            },
          ],
          loyalty: {
            accountId: "a",
            customerId: "c",
            pointsBalance: 0,
            lifetimePointsEarned: 0,
            lifetimePointsRedeemed: 0,
            nextTierPoints: null,
            reconciled: true,
            ledger: [],
          },
          wallet: {
            accountId: "w",
            customerId: "c",
            currency: "SAR",
            balance: "0.0000",
            reconciled: true,
            ledger: [],
          },
        }}
      />,
    );
    expect(
      screen.getByRole("heading", { level: 1, name: "Loyalty and wallet" }),
    ).toBeInTheDocument();
    expect(screen.getByText("Versioned rules")).toBeInTheDocument();
    expect(screen.getByText("Points ledger")).toBeInTheDocument();
    expect(screen.getAllByText("Ledger reconciled")).toHaveLength(2);
    expect(
      screen.getAllByRole("button", { name: "Review and confirm" }),
    ).toHaveLength(2);

    fireEvent.click(screen.getByText("Create a new rule"));
    fireEvent.click(screen.getByText("Create a new tier"));
    expect(screen.getByPlaceholderText("Rule code")).toHaveAccessibleName(
      "Rule code",
    );
    expect(screen.getByPlaceholderText("Tier code")).toHaveAccessibleName(
      "Tier code",
    );
    expect(screen.getAllByPlaceholderText("Amount")).toHaveLength(2);
    expect(screen.getAllByPlaceholderText("Adjustment reason")).toHaveLength(2);
    expect(
      document.querySelectorAll(
        ".loyalty-form label, .loyalty-adjustment-form label",
      ),
    ).toHaveLength(0);
  });
  it("submits a complete earning rule and reports successful creation", async () => {
    const createRule = vi.fn<(data: FormData) => Promise<void>>(() =>
      Promise.resolve(),
    );
    render(
      <LoyaltySettingsPage
        locale="en"
        state="success"
        selectedCustomerId={null}
        canManage
        canAdjustPoints={false}
        canAdjustWallet={false}
        onSearch={vi.fn()}
        onSelectCustomer={vi.fn()}
        onCreateRule={createRule}
        onCreateTier={action}
        onTransitionRule={action}
        onAdjustPoints={action}
        onAdjustWallet={action}
        onRunExpiry={action}
        data={{
          rules: [],
          tiers: [],
          customers: [],
          loyalty: null,
          wallet: null,
        }}
      />,
    );

    fireEvent.click(screen.getByText("Create a new rule"));
    fireEvent.change(screen.getByLabelText("Rule code"), {
      target: { value: "earn_test" },
    });
    const ruleEnglishName = screen.getAllByLabelText("English name")[0];
    const ruleArabicName = screen.getAllByLabelText("Arabic name")[0];
    if (ruleEnglishName === undefined || ruleArabicName === undefined)
      throw new Error("Rule name fields were not rendered");
    fireEvent.change(ruleEnglishName, {
      target: { value: "Test earning" },
    });
    fireEvent.change(ruleArabicName, {
      target: { value: "كسب تجريبي" },
    });
    fireEvent.change(screen.getByLabelText("Points per SAR"), {
      target: { value: "2" },
    });
    fireEvent.change(screen.getByLabelText("Valid from"), {
      target: { value: "2026-08-26T12:00" },
    });
    fireEvent.click(screen.getByRole("button", { name: "Create rule" }));

    await waitFor(() => {
      expect(createRule).toHaveBeenCalledOnce();
    });
    const submitted = createRule.mock.calls[0]?.[0];
    expect(submitted?.get("ruleType")).toBe("EARN");
    expect(submitted?.get("pointsPerSar")).toBe("2");
    expect(await screen.findByRole("status")).toHaveTextContent(
      "Rule created successfully.",
    );
  });
  it("normalizes a rule code and maps the selected scope into the API payload", () => {
    const form = new FormData();
    form.set("code", "earn_test");
    form.set("nameEn", "Test earning");
    form.set("nameAr", "كسب تجريبي");
    form.set("ruleType", "EARN");
    form.set("pointsPerSar", "2");
    form.set("validFrom", "2026-08-26T12:00");
    const scope: CurrentScope = {
      company: { id: "company", label: "Company" },
      legalEntity: null,
      brand: { id: "brand", label: "Brand" },
      outlet: null,
      kitchen: null,
    };

    expect(buildRuleBody(form, scope)).toMatchObject({
      code: "EARN_TEST",
      ruleType: "EARN",
      pointsPerSar: "2",
      scopeType: "BRAND",
      scopeId: "brand",
      brandId: "brand",
    });
  });
  it("lets an operator explicitly retry a recoverable load failure", () => {
    const retry = vi.fn();
    render(
      <LoyaltySettingsPage
        locale="en"
        state="integration-error"
        selectedCustomerId={null}
        canManage={false}
        canAdjustPoints={false}
        canAdjustWallet={false}
        onSearch={vi.fn()}
        onSelectCustomer={vi.fn()}
        onCreateRule={action}
        onCreateTier={action}
        onTransitionRule={action}
        onAdjustPoints={action}
        onAdjustWallet={action}
        onRunExpiry={action}
        onRetry={retry}
      />,
    );
    fireEvent.click(screen.getByRole("button", { name: "Try again" }));
    expect(retry).toHaveBeenCalledOnce();
  });
});
