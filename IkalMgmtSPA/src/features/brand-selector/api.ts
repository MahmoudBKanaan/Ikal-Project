import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { adaptBrandList } from "./model";
import { collectionContent } from "@shared/api/adapters/collection";

export async function loadBrandChoices(
  locale: ApiLocale,
  companyId: string,
  legalEntityId: string | null,
  signal?: AbortSignal,
) {
  const parameters = new URLSearchParams({ ikalCompanyId: companyId });
  if (legalEntityId !== null) parameters.set("legalEntityId", legalEntityId);
  return (
    await apiRequest({
      operationKey: "brands.search",
      path: generatedOperationPath("searchBrands", { query: parameters }),
      locale,
      parseData: (data) => adaptBrandList(collectionContent(data)),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}
