import { beforeEach, describe, expect, it, vi } from "vitest";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import { loadCustomerAddresses, loadCustomerDetail } from "./api";

vi.mock("@shared/api/client/request", () => ({ apiRequest: vi.fn() }));

const request = vi.mocked(apiRequest);
const customerId = "00000000-0000-4000-8000-000000000050";
const addressPayload = {
  id: "00000000-0000-4000-8000-000000000051",
  label: "Home",
  cityId: "00000000-0000-4000-8000-000000000052",
  neighborhoodId: "00000000-0000-4000-8000-000000000053",
  canonicalCityNameAr: "أبها",
  canonicalCityNameEn: "Abha",
  canonicalNeighborhoodNameAr: "حي النخيل",
  canonicalNeighborhoodNameEn: "Al Nakheel",
  city: "***",
  district: "***",
  locationResolutionStatus: "RESOLVED",
  addressLine: "***",
  latitude: null,
  longitude: null,
  defaultAddress: true,
};

describe("Customer detail API", () => {
  beforeEach(() => request.mockReset());

  it("loads the selected customer from the stable management detail operation", async () => {
    request.mockResolvedValueOnce({
      success: true,
      data: {
        id: customerId,
        fullName: "Customer",
        phone: "******1234",
        email: null,
        status: "ACTIVE",
        createdAt: "2026-08-27T10:00:00Z",
      },
      error: null,
      meta: {
        requestId: "request",
        timestamp: "2026-08-27T10:00:00Z",
        locale: "en",
        direction: "LTR",
      },
    });

    await expect(loadCustomerDetail("en", customerId)).resolves.toMatchObject({
      id: customerId,
    });
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        operationKey: "customers.detail",
        path: generatedOperationPath("getCustomer", {
          path: { id: customerId },
        }),
        retryMode: "safe-read",
      }),
    );
  });

  it.each([
    ["direct", [addressPayload]],
    ["paged", { content: [addressPayload] }],
  ])("normalizes %s customer-address collections", async (_shape, payload) => {
    request.mockImplementationOnce((options) =>
      Promise.resolve({
        success: true,
        data: options.parseData(payload),
        error: null,
        meta: {
          requestId: "request",
          timestamp: "2026-08-27T10:00:00Z",
          locale: "en",
          direction: "LTR",
        },
      }),
    );

    await expect(loadCustomerAddresses("en", customerId)).resolves.toEqual([
      expect.objectContaining({ id: addressPayload.id, label: "Home" }),
    ]);
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        operationKey: "customers.addresses",
        path: generatedOperationPath("list_6", {
          path: { id: customerId },
        }),
      }),
    );
  });
});
