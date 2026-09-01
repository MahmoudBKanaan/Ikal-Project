import { fireEvent, render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it, vi } from "vitest";
import { IntegrationsPage, type IntegrationsView } from "./IntegrationsPage";
import {
  adaptAccount,
  adaptInbox,
  adaptOutbox,
  adaptProvider,
  integrationAdapters,
} from "./model";

const provider = adaptProvider({
  id: "provider-1",
  code: "MOCK",
  nameEn: "Mock provider",
  nameAr: "مزود",
  type: "DELIVERY",
  status: "ACTIVE",
});
const account = adaptAccount({
  id: "account-1",
  providerId: "provider-1",
  legalEntityId: null,
  brandId: null,
  externalAccountId: "external-1",
  displayName: "Primary",
  credentialConfigured: true,
  status: "ACTIVE",
  createdAt: "2026-09-01T00:00:00Z",
  updatedAt: "2026-09-01T00:00:00Z",
});
const outbox = adaptOutbox({
  id: "outbox-1",
  aggregateType: "ORDER",
  aggregateId: "order-1",
  eventType: "ORDER_CREATED",
  status: "FAILED",
  attemptCount: 2,
  allowedActions: ["RETRY", "DEAD_LETTER"],
  nextAttemptAt: null,
  lastError: "Provider timeout",
  createdAt: "2026-09-01T00:00:00Z",
});
const inbox = adaptInbox({
  id: "inbox-1",
  provider: "MOCK",
  externalEventId: "external-event-1",
  status: "PROCESSED",
  receivedAt: "2026-09-01T00:00:00Z",
  createdAt: "2026-09-01T00:00:00Z",
});

describe("IFM-46 integrations workspace", () => {
  it("validates every transport projection and rejects malformed pages", () => {
    expect(integrationAdapters.providers({ content: [provider] })).toHaveLength(
      1,
    );
    expect(
      integrationAdapters.accounts({ content: [account] })[0]
        ?.credentialConfigured,
    ).toBe(true);
    expect(
      integrationAdapters.outbox({ content: [outbox] })[0]?.lastError,
    ).toBe("Provider timeout");
    expect(integrationAdapters.inbox({ content: [inbox] })[0]?.status).toBe(
      "PROCESSED",
    );
    expect(
      integrationAdapters.outboxDetail({
        event: outbox,
        rawPayloadAvailable: true,
        rawPayloadAuthorized: true,
        payloadJson: '{"safe":true}',
        deadLetteredAt: null,
        deadLetterReason: null,
      }).payloadJson,
    ).toContain("safe");
    expect(
      integrationAdapters.inboxDetail({
        event: inbox,
        payloadHash: "sha256:abc",
        rawPayloadRetained: false,
      }).rawPayloadRetained,
    ).toBe(false);
    expect(
      integrationAdapters.health({
        status: "DEGRADED",
        environment: "local",
        checkedAt: "2026-09-01T00:00:00Z",
        failedOutboxEvents: 1,
        deadLetterEvents: 0,
        failedInboxEvents: 0,
        providers: [
          {
            providerId: "provider-1",
            code: "MOCK",
            status: "UP",
            activeAccounts: 1,
            errorAccounts: 0,
          },
        ],
      }).providers[0]?.activeAccounts,
    ).toBe(1);
    expect(() => integrationAdapters.providers([])).toThrow(
      "Expected integration object",
    );
    expect(() =>
      adaptAccount({ ...account, credentialConfigured: "yes" }),
    ).toThrow("credentialConfigured is invalid");
  });

  it("renders every view and wires the privileged controls", () => {
    const health = integrationAdapters.health({
      status: "DEGRADED",
      environment: "local",
      checkedAt: "2026-09-01T00:00:00Z",
      failedOutboxEvents: 1,
      deadLetterEvents: 0,
      failedInboxEvents: 0,
      providers: [
        {
          providerId: "provider-1",
          code: "MOCK",
          status: "UP",
          activeAccounts: 1,
          errorAccounts: 0,
        },
      ],
    });
    const outboxDetail = integrationAdapters.outboxDetail({
      event: outbox,
      rawPayloadAvailable: true,
      rawPayloadAuthorized: true,
      payloadJson: '{"safe":true}',
      deadLetteredAt: null,
      deadLetterReason: null,
    });
    const inboxDetail = integrationAdapters.inboxDetail({
      event: inbox,
      payloadHash: "sha256:abc",
      rawPayloadRetained: false,
    });
    const actions = {
      onSave: vi.fn(),
      onRetry: vi.fn(),
      onDeadLetter: vi.fn(),
      onFault: vi.fn(),
      onClearFaults: vi.fn(),
      onRunOutbox: vi.fn(),
    };
    const renderView = (view: IntegrationsView, locale: "ar" | "en" = "en") =>
      render(
        <MemoryRouter>
          <IntegrationsPage
            locale={locale}
            view={view}
            providers={[provider]}
            accounts={[account]}
            health={health}
            outbox={[outbox]}
            inbox={[inbox]}
            outboxDetail={outboxDetail}
            inboxDetail={inboxDetail}
            selectedAccount={account}
            legalEntities={[]}
            brands={[]}
            mayManage
            mayViewRaw
            maySimulate
            busy={false}
            error={view === "providers" ? "Temporary warning" : null}
            {...actions}
          />
        </MemoryRouter>,
      );

    for (const [view, heading] of [
      ["providers", "Integration providers"],
      ["accounts", "Provider accounts"],
      ["health", "Provider health"],
      ["outbox", "Outbox"],
      ["inbox", "Inbox"],
      ["inbox-detail", "Inbox · MOCK"],
    ] as const) {
      const page = renderView(view);
      expect(
        screen.getByRole("heading", { name: heading }),
      ).toBeInTheDocument();
      page.unmount();
    }

    let page = renderView("account-editor");
    fireEvent.change(screen.getByLabelText("Display name"), {
      target: { value: "Updated account" },
    });
    fireEvent.change(screen.getByLabelText("Status"), {
      target: { value: "INACTIVE" },
    });
    fireEvent.submit(
      screen.getByRole("button", { name: "Save" }).closest("form")!,
    );
    expect(actions.onSave).toHaveBeenCalledWith(
      expect.objectContaining({
        displayName: "Updated account",
        status: "INACTIVE",
      }),
    );
    page.unmount();

    page = renderView("outbox-detail");
    fireEvent.click(screen.getByRole("button", { name: "Retry" }));
    fireEvent.click(screen.getByRole("button", { name: "Dead-letter" }));
    expect(actions.onRetry).toHaveBeenCalledWith(outbox);
    expect(actions.onDeadLetter).toHaveBeenCalledWith(outbox);
    page.unmount();

    page = renderView("faults");
    fireEvent.change(screen.getByLabelText("Provider"), {
      target: { value: "MOCK" },
    });
    fireEvent.change(screen.getByLabelText("Operation (optional)"), {
      target: { value: "publish" },
    });
    fireEvent.change(screen.getByLabelText("Mode"), {
      target: { value: "TIMEOUT" },
    });
    fireEvent.change(screen.getByLabelText("Remaining calls"), {
      target: { value: "3" },
    });
    fireEvent.submit(
      screen.getByRole("button", { name: "Activate fault" }).closest("form")!,
    );
    fireEvent.click(screen.getByRole("button", { name: "Run outbox" }));
    fireEvent.click(screen.getByRole("button", { name: "Clear faults" }));
    expect(actions.onFault).toHaveBeenCalledWith(
      expect.objectContaining({
        provider: "MOCK",
        operation: "publish",
        remainingCalls: 3,
      }),
    );
    expect(actions.onRunOutbox).toHaveBeenCalled();
    expect(actions.onClearFaults).toHaveBeenCalledWith("MOCK");
    page.unmount();

    for (const arabicView of [
      "providers",
      "accounts",
      "account-editor",
      "health",
      "outbox",
      "outbox-detail",
      "inbox",
      "inbox-detail",
      "faults",
    ] as const) {
      page = renderView(arabicView, "ar");
      expect(
        screen.getByRole("heading", { name: "التكاملات" }),
      ).toBeInTheDocument();
      page.unmount();
    }
  });
});
