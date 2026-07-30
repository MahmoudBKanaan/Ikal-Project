import type { ServerNotificationAggregate } from "./server-notification-aggregate";

export function ServerNotificationBadge({
  aggregate,
  label,
}: {
  readonly aggregate: ServerNotificationAggregate;
  readonly label: string;
}) {
  return (
    <span
      aria-label={`${label}: ${String(aggregate.count)}`}
      data-generated-at={aggregate.generatedAt}
    >
      {aggregate.count}
    </span>
  );
}
