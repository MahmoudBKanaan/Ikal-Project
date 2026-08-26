import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import { generatedOperationPath } from "@shared/api/adapters/generated-operations";
import { adaptLegalEntityList } from "./model";
import { collectionContent } from "@shared/api/adapters/collection";

export async function loadLegalEntityChoices(
  locale: ApiLocale,
  companyId: string,
  signal?: AbortSignal,
) {
  return (
    await apiRequest({
      operationKey: "legal-entities.search",
      path: generatedOperationPath("searchLegalEntities", {
        query: { ikalCompanyId: companyId },
      }),
      locale,
      parseData: (data) => adaptLegalEntityList(collectionContent(data)),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}
