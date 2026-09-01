import type { CurrentScope } from "@shared/scope/current-scope";
import { generatedOperationDescriptor } from "@shared/api/adapters/generated-operations";
import { Permission } from "@shared/permissions/permission-catalogue";

export const reportsOperations = Object.freeze({
  definitions: generatedOperationDescriptor("reportDefinitions"),
  run: generatedOperationDescriptor("runReport"),
  export: generatedOperationDescriptor("exportReport"),
  exportStatus: generatedOperationDescriptor("getReportExport"),
});
export const reportsPermissions = Object.freeze({
  read: Permission.AnalyticsRead,
  export: Permission.AnalyticsExport,
});

export interface ReportParameterDefinition {
  readonly key: string;
  readonly type: "DATE" | "SCOPE_SELECTOR";
  readonly required: boolean;
  readonly labelEn: string;
  readonly labelAr: string;
}
export interface ReportDefinitionViewModel {
  readonly code: string;
  readonly nameEn: string;
  readonly nameAr: string;
  readonly category: string;
  readonly requiredPermission: string;
  readonly acceptedScopeTypes: readonly string[];
  readonly parameters: readonly ReportParameterDefinition[];
  readonly presentations: readonly ("CARDS" | "CHART" | "TABLE")[];
  readonly drillDownPath: string;
  readonly maximumExportRows: number;
}
export interface ReportMetricViewModel {
  readonly key: string;
  readonly labelEn: string;
  readonly labelAr: string;
  readonly value: string;
  readonly valueType: "INTEGER" | "DECIMAL" | "MONEY";
  readonly currency: string | null;
}
export interface ReportResultViewModel {
  readonly code: string;
  readonly category: string;
  readonly generatedAt: string;
  readonly cards: readonly ReportMetricViewModel[];
  readonly series: readonly {
    readonly key: string;
    readonly labelEn: string;
    readonly labelAr: string;
    readonly points: readonly {
      readonly label: string;
      readonly value: string;
    }[];
  }[];
  readonly table: {
    readonly columns: readonly string[];
    readonly rows: readonly Readonly<Record<string, string>>[];
    readonly totalRows: number;
    readonly truncated: boolean;
  };
  readonly drillDowns: readonly {
    readonly labelEn: string;
    readonly labelAr: string;
    readonly path: string;
  }[];
}
export interface ReportParameters {
  readonly dateFrom: string;
  readonly dateTo: string;
}

export function adaptReportDefinitions(
  value: unknown,
): readonly ReportDefinitionViewModel[] {
  if (!Array.isArray(value)) throw new TypeError("Invalid report definitions");
  return Object.freeze(value.map(adaptDefinition));
}
export function adaptReportResult(value: unknown): ReportResultViewModel {
  const item = record(value, "report result");
  const cards = array(item["cards"], "cards").map((raw) => {
    const card = record(raw, "report card");
    const valueType = text(card["valueType"], "valueType");
    if (!["INTEGER", "DECIMAL", "MONEY"].includes(valueType))
      throw new TypeError("Invalid report value type");
    return Object.freeze({
      key: text(card["key"], "key"),
      labelEn: text(card["labelEn"], "labelEn"),
      labelAr: text(card["labelAr"], "labelAr"),
      value: decimalText(card["value"]),
      valueType: valueType as ReportMetricViewModel["valueType"],
      currency:
        card["currency"] == null ? null : text(card["currency"], "currency"),
    });
  });
  const series = array(item["series"], "series").map((raw) => {
    const entry = record(raw, "series");
    return Object.freeze({
      key: text(entry["key"], "key"),
      labelEn: text(entry["labelEn"], "labelEn"),
      labelAr: text(entry["labelAr"], "labelAr"),
      points: Object.freeze(
        array(entry["points"], "points").map((pointRaw) => {
          const point = record(pointRaw, "point");
          return Object.freeze({
            label: text(point["label"], "label"),
            value: decimalText(point["value"]),
          });
        }),
      ),
    });
  });
  const table = record(item["table"], "table");
  const columns = array(table["columns"], "columns").map((column) =>
    text(column, "column"),
  );
  const rows = array(table["rows"], "rows").map((raw) => {
    const row = record(raw, "row");
    const mapped: Record<string, string> = {};
    for (const column of columns)
      mapped[column] = text(row[column] ?? "", column, true);
    return Object.freeze(mapped);
  });
  const drillDowns = array(item["drillDowns"], "drillDowns").map((raw) => {
    const link = record(raw, "drill-down");
    const path = text(link["path"], "path");
    if (!path.startsWith("/") || path.startsWith("//"))
      throw new TypeError("Unsafe drill-down path");
    return Object.freeze({
      labelEn: text(link["labelEn"], "labelEn"),
      labelAr: text(link["labelAr"], "labelAr"),
      path,
    });
  });
  return Object.freeze({
    code: text(item["code"], "code"),
    category: text(item["category"], "category"),
    generatedAt: text(item["generatedAt"], "generatedAt"),
    cards: Object.freeze(cards),
    series: Object.freeze(series),
    table: Object.freeze({
      columns: Object.freeze(columns),
      rows: Object.freeze(rows),
      totalRows: integer(table["totalRows"]),
      truncated: table["truncated"] === true,
    }),
    drillDowns: Object.freeze(drillDowns),
  });
}
function adaptDefinition(raw: unknown): ReportDefinitionViewModel {
  const item = record(raw, "definition");
  const presentations = array(item["presentations"], "presentations").map(
    (value) => {
      const p = text(value, "presentation");
      if (!["CARDS", "CHART", "TABLE"].includes(p))
        throw new TypeError("Invalid presentation");
      return p as "CARDS" | "CHART" | "TABLE";
    },
  );
  return Object.freeze({
    code: text(item["code"], "code"),
    nameEn: text(item["nameEn"], "nameEn"),
    nameAr: text(item["nameAr"], "nameAr"),
    category: text(item["category"], "category"),
    requiredPermission: text(item["requiredPermission"], "requiredPermission"),
    acceptedScopeTypes: Object.freeze(
      array(item["acceptedScopeTypes"], "acceptedScopeTypes").map((v) =>
        text(v, "scope"),
      ),
    ),
    parameters: Object.freeze(
      array(item["parameters"], "parameters").map((value) => {
        const p = record(value, "parameter");
        const type = text(p["type"], "type");
        if (type !== "DATE" && type !== "SCOPE_SELECTOR")
          throw new TypeError("Invalid parameter type");
        return Object.freeze({
          key: text(p["key"], "key"),
          type,
          required: p["required"] === true,
          labelEn: text(p["labelEn"], "labelEn"),
          labelAr: text(p["labelAr"], "labelAr"),
        });
      }),
    ),
    presentations: Object.freeze(presentations),
    drillDownPath: text(item["drillDownPath"], "drillDownPath"),
    maximumExportRows: integer(item["maximumExportRows"]),
  });
}
export function reportsAccess(permissions: ReadonlySet<string>) {
  return Object.freeze({
    mayRead: permissions.has(reportsPermissions.read),
    mayExport: permissions.has(reportsPermissions.export),
  });
}
export interface ReportsFilters {
  readonly reportCode: string | null;
  readonly dateFrom: string | null;
  readonly dateTo: string | null;
}
export function reportsQueryKey(scope: CurrentScope, filters: ReportsFilters) {
  return [
    "reports",
    "hub",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    filters.reportCode,
    filters.dateFrom,
    filters.dateTo,
  ] as const;
}
export const reportsScopePolicy = Object.freeze({
  backendScopes: ["company", "legal-entity", "brand", "outlet", "kitchen"],
  cacheIncludesAllFiveScopes: true,
  backendAuthorizationFinal: true,
  cancelInFlightOnChange: true,
  clearQueriesOnChange: true,
  closeDetailOnChange: true,
  persistentCache: false,
  mutationsOffline: false,
});
export const reportsDisplayPolicy = Object.freeze({
  desktop: "responsive-card-grid",
  tablet: "two-column-cards",
  mobile: "stacked-cards",
  equivalentFieldsAndActions: true,
  hoverOnlyBehavior: false,
  minimumTouchTarget: 44,
  identifiers: "bdi",
  timeZone: "Asia/Riyadh",
  currency: "backend-code-and-exact-value-only",
  clientFinancialCalculations: false,
});
export const reportsPrivacyPolicy = Object.freeze({
  sensitiveFilterValuesInUrl: false,
  persistentStorage: false,
  persistentQueryCache: false,
  logs: false,
  analytics: false,
  screenshotsContainRealReportData: false,
  fixturesContainRealReportData: false,
  signedUrlsPersisted: false,
  clearOn: [
    "logout",
    "terminal-session-failure",
    "permission-loss",
    "scope-change",
    "route-exit",
    "download-complete-or-expired",
  ],
});
export const reportsAggregationPolicy = Object.freeze({
  serverGeneratedOnly: true,
  permissionFiltered: true,
  browserAggregatesUnrestrictedLists: false,
  aggregateEndpoint: generatedOperationDescriptor("runReport").split(" ", 2)[1],
  exportEndpoint: generatedOperationDescriptor("exportReport").split(" ", 2)[1],
  controlledExportEnabled: true,
});
export const reportsChartPolicy = Object.freeze({
  chartsEnabled: true,
  accessibleLabelRequired: true,
  textualSummaryRequired: true,
  tableEquivalentRequired: true,
  backendSeriesOnly: true,
  clientCalculatedSeries: false,
});
export type ReportsState =
  | {
      readonly kind:
        | "loading"
        | "empty"
        | "filtered-empty"
        | "permission-limited"
        | "not-found"
        | "validation"
        | "conflict"
        | "stale-version"
        | "rate-limited"
        | "integration-error"
        | "offline"
        | "disabled"
        | "submitting";
    }
  | {
      readonly kind: "success";
      readonly definitions: readonly ReportDefinitionViewModel[];
      readonly result: ReportResultViewModel | null;
    };
function record(value: unknown, name: string): Record<string, unknown> {
  if (typeof value !== "object" || value === null || Array.isArray(value))
    throw new TypeError(`Invalid ${name}`);
  return value as Record<string, unknown>;
}
function array(value: unknown, name: string): unknown[] {
  if (!Array.isArray(value)) throw new TypeError(`Invalid ${name}`);
  return value;
}
function text(value: unknown, name: string, empty = false): string {
  if (typeof value !== "string" || (!empty && value.trim() === ""))
    throw new TypeError(`Invalid ${name}`);
  return value;
}
function decimalText(value: unknown): string {
  const v = text(value, "decimal");
  // Anchors and the validated API field bound the match.
  // eslint-disable-next-line security/detect-unsafe-regex
  if (!/^-?\d+(?:\.\d+)?$/u.test(v)) throw new TypeError("Invalid decimal");
  return v;
}
function integer(value: unknown): number {
  if (typeof value !== "number" || !Number.isSafeInteger(value) || value < 0)
    throw new TypeError("Invalid integer");
  return value;
}
