export type SortDirection = "ASC" | "DESC";

export interface PaginationState {
  readonly page: number;
  readonly size: number;
  readonly sort: readonly string[];
  readonly direction: SortDirection;
  readonly filters: Readonly<Record<string, string>>;
}

export interface PaginationPolicy {
  readonly allowedSortFields: readonly string[];
  readonly allowedFilters: readonly string[];
  readonly defaultSort: string;
  readonly stableTieBreaker: string;
  readonly defaultSize?: number;
  readonly maxSize?: number;
}

const parseBoundedInteger = (
  value: string | null,
  fallback: number,
  minimum: number,
  maximum: number,
): number => {
  if (value === null || !/^\d+$/u.test(value)) return fallback;
  const parsed = Number(value);
  return parsed >= minimum && parsed <= maximum ? parsed : fallback;
};

export function readPagination(
  search: URLSearchParams,
  policy: PaginationPolicy,
): PaginationState {
  const maxSize = policy.maxSize ?? 100;
  const defaultSize = policy.defaultSize ?? 20;
  const allowedSort = new Set(policy.allowedSortFields);
  const requestedSort = (search.get("sort") ?? "")
    .split(",")
    .filter((field) => allowedSort.has(field))
    .slice(0, 3);
  const primarySort =
    requestedSort.length > 0 ? requestedSort : [policy.defaultSort];
  const sort = [
    ...primarySort,
    ...(primarySort.includes(policy.stableTieBreaker)
      ? []
      : [policy.stableTieBreaker]),
  ];
  const filters = Object.fromEntries(
    policy.allowedFilters.flatMap((key) => {
      const value = search.get(key);
      return value === null || value === "" ? [] : [[key, value]];
    }),
  );
  return Object.freeze({
    page: parseBoundedInteger(
      search.get("page"),
      0,
      0,
      Number.MAX_SAFE_INTEGER,
    ),
    size: parseBoundedInteger(search.get("size"), defaultSize, 1, maxSize),
    sort: Object.freeze(sort),
    direction: search.get("direction") === "ASC" ? "ASC" : "DESC",
    filters: Object.freeze(filters),
  });
}

export function writePagination(state: PaginationState): URLSearchParams {
  const search = new URLSearchParams();
  search.set("page", String(state.page));
  search.set("size", String(state.size));
  search.set("sort", state.sort.join(","));
  search.set("direction", state.direction);
  for (const [key, value] of Object.entries(state.filters).sort(([a], [b]) =>
    a.localeCompare(b),
  )) {
    search.set(key, value);
  }
  return search;
}
