import type { ReactNode } from "react";

export interface DataColumn {
  readonly key: string;
  readonly label: string;
}

export function ResponsiveDataView({
  caption,
  columns,
  rows,
  rowKeys,
}: {
  readonly caption: string;
  readonly columns: readonly DataColumn[];
  readonly rows: readonly Readonly<Record<string, ReactNode>>[];
  readonly rowKeys?: readonly string[];
}) {
  if (rows.length === 0)
    return (
      <EmptyState
        title="No results"
        description="No authorized records match the current filters."
      />
    );
  return (
    <div className="responsive-data-view">
      <table>
        <caption>{caption}</caption>
        <thead>
          <tr>
            {columns.map((column) => (
              <th key={column.key} scope="col">
                {column.label}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {rows.map((row, rowIndex) => (
            <tr key={rowKeys?.[rowIndex] ?? rowIndex}>
              {columns.map((column) => (
                <td data-label={column.label} key={column.key}>
                  {row[column.key]}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
      <div
        aria-label={`${caption} mobile cards`}
        className="data-cards"
        role="region"
      >
        {rows.map((row, rowIndex) => (
          <article key={rowKeys?.[rowIndex] ?? rowIndex}>
            {columns.map((column) => (
              <div key={column.key}>
                <strong>{column.label}</strong>
                <span>{row[column.key]}</span>
              </div>
            ))}
          </article>
        ))}
      </div>
    </div>
  );
}

export function StatusBadge({ children }: { readonly children: ReactNode }) {
  return (
    <span className="tag status-badge">
      <span aria-hidden="true" className="status-symbol">
        ●
      </span>
      {children}
    </span>
  );
}
export function ScopeChip({ children }: { readonly children: ReactNode }) {
  return <span className="tag scope-chip">{children}</span>;
}
export function PermissionTag({ children }: { readonly children: ReactNode }) {
  return <code className="tag permission-tag">{children}</code>;
}
export function InlineAlert({
  title,
  children,
}: {
  readonly title: string;
  readonly children: ReactNode;
}) {
  return (
    <div className="feedback alert" role="alert">
      <strong>{title}</strong>
      <div>{children}</div>
    </div>
  );
}
export function Toast({ message }: { readonly message: string }) {
  return (
    <div aria-live="polite" className="feedback toast" role="status">
      {message}
    </div>
  );
}
export function Banner({ message }: { readonly message: string }) {
  return (
    <div className="feedback banner" role="status">
      {message}
    </div>
  );
}
export function Progress({
  label,
  value,
}: {
  readonly label: string;
  readonly value: number;
}) {
  return (
    <label>
      {label}
      <progress max={100} value={Math.max(0, Math.min(100, value))}>
        {value}%
      </progress>
    </label>
  );
}
export function Skeleton({ label = "Loading" }: { readonly label?: string }) {
  return (
    <div
      aria-busy="true"
      aria-label={label}
      className="skeleton"
      role="status"
    />
  );
}
export function EmptyState({
  title,
  description,
}: {
  readonly title: string;
  readonly description: string;
}) {
  return (
    <section className="empty-state">
      <h2>{title}</h2>
      <p>{description}</p>
    </section>
  );
}
