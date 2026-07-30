import type { ReactNode } from "react";

export function KpiCard({
  label,
  value,
  detail,
}: {
  readonly label: string;
  readonly value: string;
  readonly detail?: string;
}) {
  return (
    <article className="kpi-card">
      <h2>{label}</h2>
      <strong>{value}</strong>
      {detail === undefined ? null : <p>{detail}</p>}
    </article>
  );
}
export function AccessibleChart({
  title,
  description,
  visual,
  table,
}: {
  readonly title: string;
  readonly description: string;
  readonly visual: ReactNode;
  readonly table: ReactNode;
}) {
  return (
    <figure>
      <figcaption>
        <strong>{title}</strong>
        <p>{description}</p>
      </figcaption>
      <div aria-hidden="true">{visual}</div>
      <div className="chart-table-alternative">{table}</div>
    </figure>
  );
}
export function Timeline({
  events,
}: {
  readonly events: readonly { readonly time: string; readonly label: string }[];
}) {
  return (
    <ol className="timeline">
      {events.map((event) => (
        <li key={`${event.time}-${event.label}`}>
          <time>{event.time}</time> {event.label}
        </li>
      ))}
    </ol>
  );
}
export function AuditDetailViewer({
  actor,
  action,
  timestamp,
  requestId,
}: {
  readonly actor: string;
  readonly action: string;
  readonly timestamp: string;
  readonly requestId: string;
}) {
  return (
    <dl className="audit-detail">
      <div>
        <dt>Actor</dt>
        <dd>{actor}</dd>
      </div>
      <div>
        <dt>Action</dt>
        <dd>{action}</dd>
      </div>
      <div>
        <dt>Time</dt>
        <dd>{timestamp}</dd>
      </div>
      <div>
        <dt>Request ID</dt>
        <dd>{requestId}</dd>
      </div>
    </dl>
  );
}
export function JsonSummaryViewer({ value }: { readonly value: unknown }) {
  return (
    <pre aria-label="Masked JSON summary">{JSON.stringify(value, null, 2)}</pre>
  );
}
export function MetricTable({
  caption,
  rows,
}: {
  readonly caption: string;
  readonly rows: readonly { readonly label: string; readonly value: string }[];
}) {
  return (
    <table>
      <caption>{caption}</caption>
      <tbody>
        {rows.map((row) => (
          <tr key={row.label}>
            <th scope="row">{row.label}</th>
            <td>{row.value}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
