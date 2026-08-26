export { maskPii } from "@shared/privacy/pii";
export type { PiiKind } from "@shared/privacy/pii";

export interface PagedListModel<TItem> {
  readonly items: readonly TItem[];
  readonly page: number;
  readonly pageSize: number;
  readonly totalItems: number;
  readonly totalPages: number;
  readonly filtered: boolean;
}

export function createPagedListModel<TItem>(input: {
  readonly items: readonly TItem[];
  readonly page: number;
  readonly pageSize: number;
  readonly filter?: (item: TItem) => boolean;
  readonly compare?: (left: TItem, right: TItem) => number;
}): PagedListModel<TItem> {
  if (!Number.isInteger(input.pageSize) || input.pageSize < 1)
    throw new TypeError("pageSize must be a positive integer");
  const filtered = input.filter
    ? input.items.filter(input.filter)
    : [...input.items];
  const sorted = filtered
    .map((item, index) => ({ item, index }))
    .sort((left, right) => {
      const compared = input.compare?.(left.item, right.item) ?? 0;
      return compared === 0 ? left.index - right.index : compared;
    })
    .map(({ item }) => item);
  const totalPages = Math.ceil(sorted.length / input.pageSize);
  const page = Math.max(0, Math.min(input.page, Math.max(0, totalPages - 1)));
  return Object.freeze({
    items: Object.freeze(
      sorted.slice(page * input.pageSize, (page + 1) * input.pageSize),
    ),
    page,
    pageSize: input.pageSize,
    totalItems: sorted.length,
    totalPages,
    filtered: input.filter !== undefined,
  });
}
