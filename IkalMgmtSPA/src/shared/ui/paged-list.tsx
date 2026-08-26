import type { ReactNode } from "react";
import { Pagination } from "./collection-controls";
import {
  EmptyState,
  ResponsiveDataView,
  type DataColumn,
} from "./data-display";
import { maskPii, type PagedListModel, type PiiKind } from "./paged-list-model";

export interface PagedListColumn<TItem> extends DataColumn {
  readonly value: (item: TItem) => ReactNode;
  readonly text?: (item: TItem) => string;
  readonly pii?: PiiKind;
}

export function PagedResponsiveList<TItem>({
  caption,
  columns,
  model,
  itemKey,
  maskSensitive = true,
  onPage,
}: {
  readonly caption: string;
  readonly columns: readonly PagedListColumn<TItem>[];
  readonly model: PagedListModel<TItem>;
  readonly itemKey: (item: TItem) => string;
  readonly maskSensitive?: boolean;
  readonly onPage: (page: number) => void;
}) {
  if (model.totalItems === 0)
    return (
      <EmptyState
        title={model.filtered ? "No matching results" : "No records"}
        description={
          model.filtered
            ? "No authorized records match the current filters."
            : "No authorized records are available."
        }
      />
    );
  const rows = model.items.map((item) => ({
    key: itemKey(item),
    cells: Object.fromEntries(
      columns.map((column) => {
        const pii = column.pii ?? "none";
        const value =
          maskSensitive && pii !== "none" && column.text !== undefined
            ? maskPii(column.text(item), pii)
            : column.value(item);
        return [column.key, value];
      }),
    ),
  }));
  return (
    <>
      <ResponsiveDataView
        caption={caption}
        columns={columns}
        rowKeys={rows.map((row) => row.key)}
        rows={rows.map((row) => row.cells)}
      />
      <Pagination
        page={model.page}
        totalPages={model.totalPages}
        onPage={onPage}
      />
    </>
  );
}
