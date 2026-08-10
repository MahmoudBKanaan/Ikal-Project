import { useState } from "react";
import type { CurrentScope } from "@shared/scope/current-scope";
import { PageMeta } from "@shared/ui/PageMeta";
import { branchSelectorQueryKey, type BranchSelectorState } from "./model";

export function BranchSelectorPage({
  locale,
  scope,
  state = { kind: "disabled" },
  onSelectOutlet,
  onSelectKitchen,
}: {
  readonly locale: "ar" | "en";
  readonly scope: CurrentScope;
  readonly state?: BranchSelectorState;
  readonly onSelectOutlet?: (outletId: string) => void;
  readonly onSelectKitchen?: (kitchenId: string) => void;
}) {
  const ar = locale === "ar";
  const [search, setSearch] = useState("");
  const normalizedSearch = search.trim().toLocaleLowerCase(locale);
  const visibleOutlets =
    state.kind === "success"
      ? state.outlets.filter((outlet) =>
          [
            outlet.name.ar,
            outlet.name.en,
            outlet.brandName?.ar ?? "",
            outlet.brandName?.en ?? "",
            outlet.city,
            outlet.type,
            outlet.status,
          ].some((value) =>
            value.toLocaleLowerCase(locale).includes(normalizedSearch),
          ),
        )
      : [];
  return (
    <section
      aria-labelledby="branch-selector-title"
      className="branch-selector-page"
      data-query-scope={branchSelectorQueryKey(scope).slice(2).join(":")}
    >
      <PageMeta
        breadcrumbs={
          ar ? ["الرئيسية", "اختيار الفرع"] : ["Home", "Branch selector"]
        }
        title={ar ? "اختيار الفرع" : "Branch selector"}
      />
      <h1 id="branch-selector-title">
        {ar ? "اختيار الفرع" : "Branch selector"}
      </h1>
      {state.kind === "success" ? (
        <>
          <label>
            {ar ? "البحث في الفروع" : "Search outlets"}
            <input
              onChange={(event) => {
                setSearch(event.currentTarget.value);
              }}
              type="search"
              value={search}
            />
          </label>
          {visibleOutlets.length === 0 ? (
            <p role="status">
              {ar ? "لا توجد فروع مطابقة" : "No outlets match the search"}
            </p>
          ) : (
            <ul className="branch-card-grid">
              {visibleOutlets.map((outlet) => (
                <li key={outlet.id}>
                  <section className="branch-card">
                    <h2>{outlet.name[locale]}</h2>
                    {outlet.brandName === null ? null : (
                      <p>{outlet.brandName[locale]}</p>
                    )}
                    <p>{outlet.city}</p>
                    <p>
                      <bdi dir="auto">{outlet.type}</bdi> · {outlet.status}
                    </p>
                    <button
                      aria-pressed={outlet.id === state.selectedOutletId}
                      disabled={outlet.status !== "ACTIVE"}
                      onClick={() => onSelectOutlet?.(outlet.id)}
                      type="button"
                    >
                      {ar ? "اختيار الفرع" : "Select outlet"}
                    </button>
                    <ul>
                      {state.kitchens
                        .filter((kitchen) => kitchen.outletId === outlet.id)
                        .map((kitchen) => (
                          <li key={kitchen.id}>
                            <button
                              aria-pressed={
                                kitchen.id === state.selectedKitchenId
                              }
                              disabled={kitchen.status !== "ACTIVE"}
                              onClick={() => onSelectKitchen?.(kitchen.id)}
                              type="button"
                            >
                              {kitchen.name[locale]}{" "}
                              <bdi dir="auto">{kitchen.type}</bdi>
                            </button>
                          </li>
                        ))}
                    </ul>
                  </section>
                </li>
              ))}
            </ul>
          )}
        </>
      ) : (
        <section aria-busy={state.kind === "loading"} role="status">
          <h2>{stateMessage(state.kind, ar)}</h2>
        </section>
      )}
    </section>
  );
}

function stateMessage(
  kind: Exclude<BranchSelectorState["kind"], "success">,
  ar: boolean,
): string {
  const messages = {
    loading: ["جارٍ تحميل الفروع", "Loading outlets"],
    empty: ["لا توجد فروع متاحة", "No outlets are available"],
    "filtered-empty": ["لا توجد نتائج للفلاتر", "No outlets match the filters"],
    "permission-limited": [
      "الوصول إلى الفروع محدود",
      "Branch access is limited",
    ],
    validation: ["تعذر تطبيق البحث", "Search could not be applied"],
    conflict: ["تم تغيير النطاق، حاول مجددًا", "Scope changed; try again"],
    "rate-limited": [
      "طلبات كثيرة، حاول لاحقًا",
      "Too many requests; try again later",
    ],
    "integration-error": ["تعذر تحميل الفروع", "Outlets could not be loaded"],
    offline: ["أنت غير متصل بالإنترنت", "You are offline"],
    disabled: ["اختيار الفرع غير متاح", "Branch selection is unavailable"],
    submitting: ["جارٍ تغيير الفرع", "Changing branch"],
  } as const;
  return messages[kind][ar ? 0 : 1];
}
