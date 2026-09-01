import { useId, useState } from "react";
import { useBackendResource } from "@shared/api/use-backend-resource";
import {
  searchSaudiCities,
  searchSaudiNeighborhoods,
  type SaudiLocationOption,
} from "./saudi-location-api";
function CatalogueAutocomplete(p: {
  readonly locale: "ar" | "en";
  readonly kind: "city" | "neighborhood";
  readonly cityId?: string;
  readonly value: SaudiLocationOption | null;
  readonly onChange: (value: SaudiLocationOption | null) => void;
  readonly required?: boolean;
}) {
  const ar = p.locale === "ar",
    listId = useId(),
    [query, setQuery] = useState(p.value?.name ?? ""),
    [page, setPage] = useState(0);
  const enabled = p.kind === "city" || Boolean(p.cityId),
    result = useBackendResource(
      JSON.stringify([
        "saudi-location",
        p.kind,
        p.cityId ?? null,
        p.locale,
        query,
        page,
      ]),
      (signal) =>
        enabled
          ? p.kind === "city"
            ? searchSaudiCities(p.locale, query, page, signal)
            : searchSaudiNeighborhoods(
                p.locale,
                p.cityId ?? "",
                query,
                page,
                signal,
              )
          : Promise.resolve({
              content: [],
              page: 0,
              size: 20,
              totalElements: 0,
              totalPages: 0,
              hasNext: false,
              hasPrevious: false,
            }),
    );
  const data = result.kind === "success" ? result.value : null,
    label =
      p.kind === "city"
        ? ar
          ? "المدينة"
          : "City"
        : ar
          ? "الحي"
          : "Neighborhood";
  return (
    <div>
      <label>
        {label}
        <input
          aria-autocomplete="list"
          aria-controls={listId}
          aria-expanded={data !== null && data.content.length > 0}
          autoComplete="off"
          disabled={!enabled}
          required={p.required}
          role="combobox"
          value={query}
          onChange={(e) => {
            setQuery(e.target.value);
            setPage(0);
            p.onChange(null);
          }}
        />
      </label>
      <div id={listId} role="listbox" aria-label={`${label} results`}>
        {result.kind === "loading" ? (
          <p role="status">{ar ? "جارٍ البحث…" : "Searching…"}</p>
        ) : (
          data?.content.map((value) => (
            <button
              aria-selected={p.value?.id === value.id}
              key={value.id}
              onClick={() => {
                p.onChange(value);
                setQuery(value.name);
              }}
              role="option"
              type="button"
            >
              <span>{value.name}</span>
              {" · "}
              <bdi>{value.officialCode}</bdi>
            </button>
          ))
        )}
      </div>
      {data && data.totalPages > 1 ? (
        <div>
          <button
            disabled={!data.hasPrevious}
            onClick={() => {
              setPage((v) => v - 1);
            }}
            type="button"
          >
            {ar ? "السابق" : "Previous"}
          </button>
          <span>
            {ar
              ? `صفحة ${data.page + 1} من ${data.totalPages}`
              : `Page ${data.page + 1} of ${data.totalPages}`}
          </span>
          <button
            disabled={!data.hasNext}
            onClick={() => {
              setPage((v) => v + 1);
            }}
            type="button"
          >
            {ar ? "التالي" : "Next"}
          </button>
        </div>
      ) : null}
    </div>
  );
}
export function SaudiCityAutocomplete(p: {
  readonly locale: "ar" | "en";
  readonly value: SaudiLocationOption | null;
  readonly onChange: (value: SaudiLocationOption | null) => void;
  readonly required?: boolean;
}) {
  return (
    <CatalogueAutocomplete key={p.value?.id ?? "empty"} {...p} kind="city" />
  );
}
export function SaudiNeighborhoodAutocomplete(p: {
  readonly locale: "ar" | "en";
  readonly cityId: string;
  readonly value: SaudiLocationOption | null;
  readonly onChange: (value: SaudiLocationOption | null) => void;
  readonly required?: boolean;
}) {
  return (
    <CatalogueAutocomplete
      key={`${p.cityId}:${p.value?.id ?? "empty"}`}
      {...p}
      kind="neighborhood"
    />
  );
}
export function SaudiLocationFields(p: {
  readonly locale: "ar" | "en";
  readonly initialCityId?: string;
  readonly initialNeighborhoodId?: string;
  readonly neighborhoodRequired?: boolean;
}) {
  const [city, setCity] = useState<SaudiLocationOption | null>(null),
    [cityId, setCityId] = useState(p.initialCityId ?? ""),
    [neighborhood, setNeighborhood] = useState<SaudiLocationOption | null>(
      null,
    ),
    [neighborhoodId, setNeighborhoodId] = useState(
      p.initialNeighborhoodId ?? "",
    );
  return (
    <>
      <SaudiCityAutocomplete
        locale={p.locale}
        onChange={(value) => {
          setCity(value);
          setCityId(value?.id ?? "");
          setNeighborhood(null);
          setNeighborhoodId("");
        }}
        required={!cityId}
        value={city}
      />
      <input name="cityId" type="hidden" value={cityId} />
      <SaudiNeighborhoodAutocomplete
        cityId={cityId}
        locale={p.locale}
        onChange={(value) => {
          setNeighborhood(value);
          setNeighborhoodId(value?.id ?? "");
        }}
        required={p.neighborhoodRequired === true && !neighborhoodId}
        value={neighborhood}
      />
      <input name="neighborhoodId" type="hidden" value={neighborhoodId} />
    </>
  );
}
