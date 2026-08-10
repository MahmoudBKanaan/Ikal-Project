import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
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
      path: `/api/v1/legal-entities?ikalCompanyId=${encodeURIComponent(companyId)}`,
      locale,
      parseData: (data) => adaptLegalEntityList(collectionContent(data)),
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}
