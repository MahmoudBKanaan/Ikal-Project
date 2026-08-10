import { apiRequest } from "@shared/api/client/request";
import type { ApiLocale } from "@shared/api/contracts/api-response";
import type { CurrentScope } from "@shared/scope/current-scope";
import type { DashboardProjectionViewModel } from "./dashboard-model";
import { parseUtcInstant } from "@shared/api/adapters/date-time";

export async function loadDashboard(
  locale: ApiLocale,
  scope: CurrentScope,
  signal?: AbortSignal,
): Promise<DashboardProjectionViewModel> {
  const parameters = new URLSearchParams();
  if (scope.legalEntity) parameters.set("legalEntityId", scope.legalEntity.id);
  if (scope.brand) parameters.set("brandId", scope.brand.id);
  if (scope.outlet) parameters.set("outletId", scope.outlet.id);
  if (scope.kitchen) parameters.set("kitchenId", scope.kitchen.id);
  const query = parameters.toString();
  return (
    await apiRequest({
      operationKey: "dashboard.get",
      path: `/api/v1/dashboard${query === "" ? "" : `?${query}`}`,
      locale,
      parseData: adaptDashboard,
      retryMode: "safe-read",
      ...(signal === undefined ? {} : { signal }),
    })
  ).data;
}

function adaptDashboard(value: unknown): DashboardProjectionViewModel {
  const record = asRecord(value, "dashboard");
  const stagesValue = record["orderStages"];
  const stages =
    stagesValue === null
      ? null
      : Object.entries(asRecord(stagesValue, "dashboard.orderStages")).map(
          ([code, count]) => ({
            code,
            count: requiredNumber(count, `dashboard.orderStages.${code}`),
          }),
        );
  const quickActions = record["quickActions"];
  if (!Array.isArray(quickActions)) {
    throw new TypeError("dashboard.quickActions must be an array");
  }
  return Object.freeze({
    state: "success",
    generatedAt: parseUtcInstant(record["generatedAt"]),
    orderKpis:
      stages === null
        ? null
        : Object.freeze({
            orderCount: stages.reduce((total, stage) => total + stage.count, 0),
            total: null,
            stages: Object.freeze(stages),
          }),
    unresolvedComplaints: optionalNumber(record["unresolvedComplaints"]),
    openApplications: optionalNumber(record["openApplications"]),
    pendingHrRequests: optionalNumber(record["pendingHrRequests"]),
    securityAlerts: optionalNumber(record["unresolvedSecurityAlerts"]),
    quickActions: Object.freeze(
      quickActions.map((item) => {
        const action = asRecord(item, "dashboard.quickAction");
        const code = requiredString(
          action["code"],
          "dashboard.quickAction.code",
        );
        return Object.freeze({ code, label: code, enabled: true });
      }),
    ),
  });
}

function asRecord(value: unknown, name: string): Record<string, unknown> {
  if (typeof value !== "object" || value === null || Array.isArray(value)) {
    throw new TypeError(`${name} must be an object`);
  }
  return value as Record<string, unknown>;
}
function requiredString(value: unknown, name: string): string {
  if (typeof value !== "string" || value.length === 0)
    throw new TypeError(`${name} must be a string`);
  return value;
}
function requiredNumber(value: unknown, name: string): number {
  if (typeof value !== "number" || !Number.isFinite(value))
    throw new TypeError(`${name} must be a number`);
  return value;
}
function optionalNumber(value: unknown): number | null {
  return value === null ? null : requiredNumber(value, "dashboard count");
}
