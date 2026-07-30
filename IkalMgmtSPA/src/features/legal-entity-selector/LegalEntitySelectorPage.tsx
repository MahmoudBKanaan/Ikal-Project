import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import {
  legalEntityListQueryKey,
  type LegalEntitySelectorState,
} from "./model";

const messages: Record<
  Exclude<LegalEntitySelectorState["kind"], "success">,
  readonly [string, string]
> = {
  loading: ["جارٍ تحميل الكيانات القانونية", "Loading legal entities"],
  empty: ["لا توجد كيانات قانونية", "No legal entities are available"],
  "filtered-empty": ["لا توجد نتائج مطابقة", "No legal entities match"],
  "permission-limited": [
    "الوصول إلى الكيانات محدود",
    "Legal entity access is limited",
  ],
  validation: ["تعذر تطبيق البحث", "Search could not be applied"],
  conflict: ["تم تغيير النطاق، حاول مجددًا", "Scope changed; try again"],
  "rate-limited": [
    "طلبات كثيرة، حاول لاحقًا",
    "Too many requests; try again later",
  ],
  "integration-error": [
    "تعذر تحميل الكيانات",
    "Legal entities could not be loaded",
  ],
  offline: ["أنت غير متصل بالإنترنت", "You are offline"],
  disabled: ["اختيار الكيان غير متاح", "Legal entity selection is unavailable"],
  submitting: ["جارٍ تغيير الكيان", "Changing legal entity"],
};

export function LegalEntitySelectorPage({
  locale,
  scope,
  state = { kind: "disabled" },
  onSelect,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: LegalEntitySelectorState;
  readonly onSelect?: (legalEntityId: string | null) => void;
}) {
  const ar = locale === "ar";
  return (
    <section
      aria-labelledby="legal-entity-selector-title"
      className="legal-entity-selector-page"
      data-query-scope={legalEntityListQueryKey(scope).slice(2).join(":")}
    >
      <PageMeta
        breadcrumbs={
          ar
            ? ["الرئيسية", "اختيار الكيان القانوني"]
            : ["Home", "Legal entity selector"]
        }
        title={ar ? "اختيار الكيان القانوني" : "Legal entity selector"}
      />
      <h1 id="legal-entity-selector-title">
        {ar ? "اختيار الكيان القانوني" : "Legal entity selector"}
      </h1>
      <p>
        {ar
          ? "الكيان القانوني والعلامة التجارية مفهومان مستقلان؛ قد يرتبط كيان بعدة علامات وقد تعمل علامة دون ربط مباشر."
          : "Legal entities and brands are independent concepts: one entity may relate to multiple brands, and a brand may operate without a direct link."}
      </p>
      {state.kind === "success" ? (
        <>
          {state.companyWideAllowed ? (
            <button
              aria-pressed={state.selectedId === null}
              onClick={() => onSelect?.(null)}
              type="button"
            >
              {ar ? "نطاق الشركة بالكامل" : "Company-wide context"}
            </button>
          ) : null}
          <ul className="legal-entity-card-grid">
            {state.entities.map((entity) => (
              <li key={entity.id}>
                <button
                  aria-pressed={entity.id === state.selectedId}
                  className="legal-entity-card"
                  disabled={entity.status !== "ACTIVE"}
                  onClick={() => onSelect?.(entity.id)}
                  type="button"
                >
                  <strong>{entity.name[locale]}</strong>
                  <span>{entity.city}</span>
                  <span>{entity.status}</span>
                  {entity.linkedBrands === null ? null : (
                    <span>
                      {ar ? "العلامات المرتبطة:" : "Linked brands:"}{" "}
                      {entity.linkedBrands.map((brand) => (
                        <bdi dir="auto" key={brand.id}>
                          {brand.name[locale]}
                        </bdi>
                      ))}
                    </span>
                  )}
                </button>
              </li>
            ))}
          </ul>
        </>
      ) : (
        <section aria-busy={state.kind === "loading"} role="status">
          <h2>{messages[state.kind][ar ? 0 : 1]}</h2>
        </section>
      )}
    </section>
  );
}
