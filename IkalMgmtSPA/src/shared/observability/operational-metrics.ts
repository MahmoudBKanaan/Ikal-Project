export type OperationalMetricName =
  | "auth.login.duration"
  | "auth.session_refresh.duration"
  | "api.request.duration"
  | "file.upload.failure"
  | "orders.board_refresh.duration"
  | "route.render.duration";

export type MetricOutcome = "success" | "failure" | "cancelled";
export type HttpStatusClass = "none" | "2xx" | "4xx" | "5xx";

export interface OperationalMetric {
  readonly name: OperationalMetricName;
  readonly value: number;
  readonly unit: "millisecond" | "count";
  readonly outcome: MetricOutcome;
  readonly statusClass: HttpStatusClass;
  readonly environment: "local" | "dev" | "staging" | "production";
  readonly release: string;
}

export interface OperationalMetricSink {
  readonly record: (metric: OperationalMetric) => void;
}

export function recordOperationalMetric(
  sink: OperationalMetricSink,
  metric: OperationalMetric,
): void {
  if (!Number.isFinite(metric.value) || metric.value < 0) {
    throw new Error("Operational metric value must be finite and non-negative");
  }
  sink.record(Object.freeze({ ...metric }));
}
