import type { CurrentScope } from "@shared/scope/current-scope";
import {
  formatRiyadhInstant,
  parseUtcInstant,
} from "@shared/api/adapters/date-time";
import { formatMoney, parseMoney } from "@shared/api/adapters/money";

export const reportsOperations = Object.freeze({
  hub: null,
  orders: null,
  complaints: null,
  recruitment: null,
  hr: null,
  security: null,
  export: null,
});

export const reportsPermissions = Object.freeze({
  read: null,
  export: null,
});

export const mvpReportCatalogue = Object.freeze([
  Object.freeze({ code: "orders", sensitivity: "operational" }),
  Object.freeze({ code: "complaints", sensitivity: "customer-sensitive" }),
  Object.freeze({ code: "recruitment", sensitivity: "applicant-sensitive" }),
  Object.freeze({ code: "hr", sensitivity: "employee-sensitive" }),
  Object.freeze({ code: "security", sensitivity: "security-sensitive" }),
] as const);

export type MvpReportCode = (typeof mvpReportCatalogue)[number]["code"];

export const reportAggregateFeatureGates: Readonly<
  Record<MvpReportCode, false>
> = Object.freeze({
  orders: false,
  complaints: false,
  recruitment: false,
  hr: false,
  security: false,
});

export function reportAggregateIsEnabled(code: MvpReportCode): boolean {
  return reportAggregateFeatureGates[code];
}

export function formatReportInstant(
  value: unknown,
  locale: "ar" | "en",
): string {
  return formatRiyadhInstant(parseUtcInstant(value), locale);
}

export function formatReportSar(value: unknown, locale: "ar" | "en"): string {
  const money = parseMoney(value);
  if (money.currency !== "SAR")
    throw new TypeError("MVP report money must use backend-provided SAR");
  return formatMoney(money, locale);
}

export interface ReportsHubViewModel {
  readonly contractStatus: "unavailable";
  readonly sections: readonly [];
}

const noReportSections: readonly [] = [];

export function unavailableReportsHub(): ReportsHubViewModel {
  return Object.freeze({
    contractStatus: "unavailable",
    sections: noReportSections,
  });
}

export function reportsAccess(permissions: ReadonlySet<string>) {
  void permissions;
  return Object.freeze({
    mayRead: false,
    mayExport: false,
  });
}

export interface ReportsFilters {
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
    filters.dateFrom,
    filters.dateTo,
  ] as const;
}

export const reportsScopePolicy = Object.freeze({
  backendScopes: [],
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
  aggregateEndpoint: null,
  exportEndpoint: null,
  drillDownContracts: null,
  controlledExportEnabled: false,
  perReportFeatureGates: true,
  activateOnlyWithImplementedAggregate: true,
});

export const reportsChartPolicy = Object.freeze({
  chartsEnabled: false,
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
      readonly hub: ReportsHubViewModel;
    };
