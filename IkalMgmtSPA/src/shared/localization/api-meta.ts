import type { ApiMeta } from "@shared/api/contracts/api-response";
import { applyDocumentLocale } from "./document-locale";

export function applyApiMetaToDocument(meta: ApiMeta): void {
  applyDocumentLocale(meta.locale, meta.direction);
}
