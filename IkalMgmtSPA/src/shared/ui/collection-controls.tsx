export function Pagination({
  page,
  totalPages,
  onPage,
}: {
  readonly page: number;
  readonly totalPages: number;
  readonly onPage: (page: number) => void;
}) {
  return (
    <nav aria-label="Pagination">
      <button
        disabled={page <= 0}
        onClick={() => {
          onPage(page - 1);
        }}
        type="button"
      >
        Previous
      </button>
      <span>
        Page {page + 1} of {totalPages}
      </span>
      <button
        disabled={page + 1 >= totalPages}
        onClick={() => {
          onPage(page + 1);
        }}
        type="button"
      >
        Next
      </button>
    </nav>
  );
}
export function SortControl({
  fields,
}: {
  readonly fields: readonly string[];
}) {
  return (
    <label className="md-select-control">
      <span className="visually-hidden">Sort</span>
      <select aria-label="Sort">
        <option disabled value="">
          Sort
        </option>
        {fields.map((field) => (
          <option key={field}>{field}</option>
        ))}
      </select>
    </label>
  );
}
export function FilterBar({ children }: { readonly children: ReactNode }) {
  return (
    <form className="filter-bar" role="search">
      {children}
    </form>
  );
}
export function SavedFilterPlaceholder() {
  return (
    <button aria-disabled="true" disabled type="button">
      Saved filters unavailable
    </button>
  );
}
export function SearchControl({
  label = "Search",
}: {
  readonly label?: string;
}) {
  return (
    <label className="md-search-control">
      <span className="visually-hidden">{label}</span>
      <input aria-label={label} placeholder={label} type="search" />
    </label>
  );
}
export function DateRangeControl() {
  return (
    <fieldset>
      <legend>Date range</legend>
      <label>
        From
        <input type="date" />
      </label>
      <label>
        To
        <input type="date" />
      </label>
    </fieldset>
  );
}
export function ExportControl({
  authorized,
  onExport,
}: {
  readonly authorized: boolean;
  readonly onExport: () => void;
}) {
  return (
    <button disabled={!authorized} onClick={onExport} type="button">
      Export
    </button>
  );
}
import type { ReactNode } from "react";
