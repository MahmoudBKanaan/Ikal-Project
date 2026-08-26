import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { brandListQueryKey, type BrandSelectorState } from "./model";

const messages: Record<
  Exclude<BrandSelectorState["kind"], "success">,
  readonly [string, string]
> = {
  loading: ["جارٍ تحميل العلامات", "Loading brands"],
  empty: ["لا توجد علامات متاحة", "No brands are available"],
  "filtered-empty": ["لا توجد علامات مطابقة", "No brands match the search"],
  "permission-limited": [
    "ليس لديك صلاحية عرض العلامات",
    "You cannot view brands",
  ],
  validation: ["تعذر تطبيق البحث", "Search could not be applied"],
  conflict: ["تم تغيير النطاق، حاول مجددًا", "Scope changed; try again"],
  "rate-limited": [
    "طلبات كثيرة، حاول لاحقًا",
    "Too many requests; try again later",
  ],
  "integration-error": ["تعذر تحميل العلامات", "Brands could not be loaded"],
  offline: ["أنت غير متصل بالإنترنت", "You are offline"],
  disabled: ["اختيار العلامة غير متاح", "Brand selection is unavailable"],
  submitting: ["جارٍ تغيير العلامة", "Changing brand"],
};

export function BrandSelectorPage({
  locale,
  scope,
  state = { kind: "disabled" },
  onSelect,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: BrandSelectorState;
  readonly onSelect?: (brandId: string | null) => void;
}) {
  const ar = locale === "ar";
  const key = brandListQueryKey(scope);
  return (
    <section
      aria-labelledby="brand-selector-title"
      className="brand-selector-page"
      data-query-scope={key.slice(2).join(":")}
    >
      <PageMeta
        breadcrumbs={
          ar ? ["الرئيسية", "اختيار العلامة"] : ["Home", "Brand selector"]
        }
        title={ar ? "اختيار العلامة" : "Brand selector"}
      />
      <h1 id="brand-selector-title">
        {ar ? "اختيار العلامة" : "Brand selector"}
      </h1>
      {state.kind === "success" ? (
        <>
          {state.allBrandsAllowed ? (
            <button
              aria-pressed={state.selectedBrandId === null}
              onClick={() => onSelect?.(null)}
              type="button"
            >
              {ar ? "كل العلامات" : "All brands"}
            </button>
          ) : null}
          <ul className="brand-card-grid">
            {state.brands.map((brand) => (
              <li key={brand.id}>
                <button
                  aria-pressed={brand.id === state.selectedBrandId}
                  className="brand-card"
                  disabled={brand.status !== "ACTIVE"}
                  onClick={() => onSelect?.(brand.id)}
                  type="button"
                >
                  {brand.imageUrl === null ? null : (
                    <img
                      alt=""
                      className="brand-card-image"
                      decoding="async"
                      height="180"
                      loading="lazy"
                      src={brand.imageUrl}
                      width="320"
                    />
                  )}
                  <strong>{brand.name[locale]}</strong>
                  <bdi dir="auto">{brand.code}</bdi>
                  <span>{brand.status}</span>
                  {brand.outletCount === null ? null : (
                    <span>
                      {ar ? "الفروع:" : "Outlets:"} {brand.outletCount}
                    </span>
                  )}
                  {brand.effectiveScope === null ? null : (
                    <span>
                      {ar ? "نطاق الصلاحية:" : "Permission scope:"}{" "}
                      <bdi dir="auto">{brand.effectiveScope}</bdi>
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
