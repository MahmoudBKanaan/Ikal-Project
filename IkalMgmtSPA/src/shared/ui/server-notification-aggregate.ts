export interface ServerNotificationAggregate {
  readonly count: number;
  readonly generatedAt: string;
}

export function parseServerNotificationAggregate(
  value: unknown,
): ServerNotificationAggregate {
  if (typeof value !== "object" || value === null) {
    throw new Error("Notification aggregate contract is invalid");
  }
  const record = value as Record<string, unknown>;
  if (
    typeof record["count"] !== "number" ||
    !Number.isSafeInteger(record["count"]) ||
    record["count"] < 0 ||
    typeof record["generatedAt"] !== "string" ||
    Number.isNaN(Date.parse(record["generatedAt"]))
  ) {
    throw new Error("Notification aggregate contract is invalid");
  }
  return Object.freeze({
    count: record["count"],
    generatedAt: record["generatedAt"],
  });
}
