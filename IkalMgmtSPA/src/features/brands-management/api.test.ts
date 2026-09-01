import { beforeEach, describe, expect, it, vi } from "vitest";

const { apiRequestMock } = vi.hoisted(() => ({
  apiRequestMock: vi.fn(),
}));

vi.mock("@shared/api/client/request", () => ({
  apiRequest: apiRequestMock,
}));

import { loadManagedBrands } from "./api";

const id = "00000000-0000-4000-8000-000000000001";

describe("brands management API", () => {
  beforeEach(() => {
    apiRequestMock.mockReset();
  });

  it("hydrates lightweight search summaries before exposing editable brands", async () => {
    apiRequestMock.mockImplementation(
      async (options: {
        readonly operationKey: string;
        readonly parseData: (value: unknown) => unknown;
      }) => {
        const value =
          options.operationKey === "brands.search"
            ? {
                content: [
                  {
                    id,
                    ikalCompanyId: id,
                    legalEntityId: null,
                    nameEn: "Luqma",
                    nameAr: "لقمة",
                    brandCode: "LUQMA",
                    status: "ACTIVE",
                  },
                ],
              }
            : {
                id,
                ikalCompanyId: id,
                legalEntityId: null,
                nameEn: "Luqma",
                nameAr: "لقمة",
                brandCode: "LUQMA",
                brandType: "TRADITIONAL_KITCHEN",
                positioning: "CORE",
                descriptionEn: "Saudi comfort food",
                descriptionAr: "أطباق سعودية",
                status: "ACTIVE",
              };
        return { data: options.parseData(value) };
      },
    );

    await expect(loadManagedBrands("en", id)).resolves.toMatchObject([
      {
        id,
        code: "LUQMA",
        type: "TRADITIONAL_KITCHEN",
        positioning: "CORE",
      },
    ]);
    expect(apiRequestMock).toHaveBeenCalledTimes(2);
    expect(apiRequestMock.mock.calls[0]?.[0]).toMatchObject({
      operationKey: "brands.search",
    });
    expect(apiRequestMock.mock.calls[1]?.[0]).toMatchObject({
      operationKey: "brands.get",
      path: `/api/v1/brands/${id}`,
    });
  });
});
