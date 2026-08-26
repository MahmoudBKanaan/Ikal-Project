import { beforeEach, describe, expect, it, vi } from "vitest";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import type { CurrentScope } from "@shared/scope/current-scope";
import { loadLoyaltySettings } from "./api";

vi.mock("@shared/api/client/request", () => ({ apiRequest: vi.fn() }));

const request = vi.mocked(apiRequest);
const meta = {
  requestId: "request",
  timestamp: "2026-08-25T10:00:00Z",
  locale: "en" as const,
  direction: "LTR" as const,
};
const scope: CurrentScope = {
  company: { id: "company", label: "Company" },
  legalEntity: null,
  brand: { id: "brand", label: "Brand" },
  outlet: null,
  kitchen: null,
};

describe("Loyalty settings startup API", () => {
  beforeEach(() => request.mockReset());

  it("loads rules, tiers, and customer choices through the generated safe-read operations", async () => {
    request
      .mockResolvedValueOnce({
        success: true,
        data: [
          {
            id: "company-rule",
            code: "EARN_COMPANY",
            ruleVersion: 1,
            nameEn: "Company earning",
            nameAr: "اكتساب الشركة",
            ruleType: "EARN",
            pointsPerSar: "1.0000",
            sarPerPoint: null,
            minimumPoints: 0,
            expiryDays: null,
            scopeType: "IKAL_COMPANY",
            scopeId: null,
            validFrom: "2026-08-25T00:00:00Z",
            validTo: null,
            status: "ACTIVE",
            version: 1,
          },
        ],
        error: null,
        meta,
      })
      .mockResolvedValueOnce({
        success: true,
        data: [
          {
            id: "tier",
            code: "BASE",
            nameEn: "Base",
            nameAr: "أساسي",
            thresholdPoints: 0,
            benefits: {},
            status: "ACTIVE",
            version: 1,
          },
        ],
        error: null,
        meta,
      })
      .mockResolvedValueOnce({
        success: true,
        data: [
          {
            id: "customer",
            displayName: "Customer",
            maskedPhone: "******1234",
            status: "ACTIVE",
          },
        ],
        error: null,
        meta,
      });

    await expect(
      loadLoyaltySettings("en", scope, "", null),
    ).resolves.toMatchObject({
      rules: [{ id: "company-rule" }],
      tiers: [{ id: "tier" }],
      customers: [{ id: "customer" }],
      loyalty: null,
      wallet: null,
    });
    expect(request).toHaveBeenCalledTimes(3);
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        path: generatedOperationPath("searchLoyaltyRules"),
        retryMode: "safe-read",
      }),
    );
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        path: generatedOperationPath("listLoyaltyTiers"),
        retryMode: "safe-read",
      }),
    );
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        path: generatedOperationPath("searchLoyaltyCustomers"),
        retryMode: "safe-read",
      }),
    );
  });

  it("unwraps the paginated management response before adapting customer choices", () => {
    request.mockImplementationOnce((options) =>
      Promise.resolve({
        success: true,
        data: options.parseData([]),
        error: null,
        meta,
      }),
    );
    request.mockImplementationOnce((options) =>
      Promise.resolve({
        success: true,
        data: options.parseData([]),
        error: null,
        meta,
      }),
    );
    request.mockImplementationOnce((options) =>
      Promise.resolve({
        success: true,
        data: options.parseData({
          content: [
            {
              id: "customer",
              displayName: "Customer",
              maskedPhone: "******1234",
              status: "ACTIVE",
            },
          ],
          page: 0,
          size: 20,
          totalElements: 1,
          totalPages: 1,
        }),
        error: null,
        meta,
      }),
    );

    return expect(
      loadLoyaltySettings("en", scope, "", null),
    ).resolves.toMatchObject({ customers: [{ id: "customer" }] });
  });

  it("does not let an unavailable wallet read break a loyalty-manager customer view", async () => {
    request
      .mockResolvedValueOnce({
        success: true,
        data: [],
        error: null,
        meta,
      })
      .mockResolvedValueOnce({
        success: true,
        data: [],
        error: null,
        meta,
      })
      .mockResolvedValueOnce({
        success: true,
        data: [
          {
            id: "customer",
            displayName: "Customer",
            maskedPhone: "******1234",
            status: "ACTIVE",
          },
        ],
        error: null,
        meta,
      })
      .mockResolvedValueOnce({
        success: true,
        data: {
          accountId: "account",
          customerId: "customer",
          pointsBalance: 10,
          lifetimePointsEarned: 10,
          lifetimePointsRedeemed: 0,
          nextTierPoints: null,
          reconciled: true,
          ledger: [],
        },
        error: null,
        meta,
      });

    await expect(
      loadLoyaltySettings("en", scope, "", "customer", undefined, {
        loyalty: true,
        wallet: false,
      }),
    ).resolves.toMatchObject({
      loyalty: { accountId: "account" },
      wallet: null,
    });
    expect(request).toHaveBeenCalledTimes(4);
    expect(request).not.toHaveBeenCalledWith(
      expect.objectContaining({
        path: generatedOperationPath("getManagementWalletAccount", {
          path: { customerId: "customer" },
        }),
      }),
    );
  });
});
