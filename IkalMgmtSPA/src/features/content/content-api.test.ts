import { beforeEach, describe, expect, it, vi } from "vitest";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { apiRequest } from "@shared/api/client/request";
import { loadHeroImages } from "./api";

vi.mock("@shared/api/client/request", () => ({ apiRequest: vi.fn() }));

const request = vi.mocked(apiRequest);
const brandId = "00000000-0000-0000-0000-000000000104";

describe("Luqma content API", () => {
  beforeEach(() => request.mockReset());

  it("loads the management hero carousel instead of the public offers feed", async () => {
    request.mockImplementationOnce(
      (options) =>
        Promise.resolve({
          data: options.parseData({
            content: [
              {
                id: "82000000-0000-4000-8000-000000000001",
                brandId,
                fileAssetId: null,
                imageUrl: "/catalog/v1/luqma/heroes/mobile/01.webp",
                altTextEn: "Luqma home offer",
                altTextAr: "عرض لقمة الرئيسي",
                sortOrder: 0,
                pixelWidth: 1280,
                pixelHeight: 592,
              },
            ],
          }),
        }) as never,
    );

    await expect(loadHeroImages("en", brandId)).resolves.toHaveLength(1);
    expect(request).toHaveBeenCalledWith(
      expect.objectContaining({
        operationKey: "content.hero-images.list",
        path: generatedOperationPath("list_3", { query: { brandId } }),
        retryMode: "safe-read",
      }),
    );
  });
});
