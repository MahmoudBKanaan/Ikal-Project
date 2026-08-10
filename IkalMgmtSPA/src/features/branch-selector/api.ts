import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { adaptKitchenList, adaptOutletList } from "./model";
import { collectionContent } from "@shared/api/adapters/collection";

export async function loadBranchChoices(
  locale: ApiLocale,
  companyId: string,
  brandId: string | null,
  signal?: AbortSignal,
) {
  const outletParameters = new URLSearchParams({ ikalCompanyId: companyId });
  if (brandId !== null) outletParameters.set("brandId", brandId);
  const [outlets, kitchens] = await Promise.all([
    apiRequest({
      operationKey: "outlets.search",
      path: `/api/v1/outlets?${outletParameters.toString()}`,
      locale,
      parseData: (data) => adaptOutletList(collectionContent(data)),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    }),
    apiRequest({
      operationKey: "kitchens.search",
      path: `/api/v1/kitchens?ikalCompanyId=${encodeURIComponent(companyId)}`,
      locale,
      parseData: (data) => adaptKitchenList(collectionContent(data)),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    }),
  ]);
  return { outlets: outlets.data, kitchens: kitchens.data };
}
