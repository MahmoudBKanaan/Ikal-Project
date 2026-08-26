import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";
import type { Money } from "@shared/api/adapters/money";
import type { UtcInstant } from "@shared/api/adapters/date-time";

export const dashboardDependencyId = "IFM-DASHBOARD-PROJECTION";

export interface DashboardUnavailableViewModel {
  readonly state: "backend-dependency";
  readonly dependencyId: typeof dashboardDependencyId;
}

export type DashboardTransientState =
  | "loading"
  | "empty"
  | "filtered-empty"
  | "permission-limited"
  | "validation"
  | "conflict"
  | "rate-limited"
  | "integration-error"
  | "offline"
  | "disabled";

export interface DashboardCount {
  readonly code: string;
  readonly count: number;
}

export interface DashboardFinanceViewModel {
  readonly purchaseOrders: number | null;
  readonly payrollRuns: number | null;
  readonly unpostedJournals: number | null;
}

export interface DashboardProjectionViewModel {
  readonly state: "success";
  readonly generatedAt: UtcInstant;
  readonly orderKpis: {
    readonly orderCount: number;
    readonly total: Money | null;
    readonly stages: readonly DashboardCount[];
  } | null;
  readonly unresolvedComplaints: number | null;
  readonly openApplications: number | null;
  readonly pendingHrRequests: number | null;
  readonly securityAlerts: number | null;
  readonly inventoryItems: number | null;
  readonly finance: DashboardFinanceViewModel | null;
  readonly quickActions: readonly {
    readonly code: string;
    readonly label: string;
    readonly enabled: boolean;
    readonly href?: string;
  }[];
}

export type DashboardViewState =
  | DashboardUnavailableViewModel
  | DashboardProjectionViewModel
  | { readonly state: DashboardTransientState };

export function createDashboardUnavailableViewModel(): DashboardUnavailableViewModel {
  return Object.freeze({
    state: "backend-dependency",
    dependencyId: dashboardDependencyId,
  });
}

export function dashboardProjectionQueryKey(scope: CurrentScope) {
  return [
    "dashboard",
    "projection",
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
  ];
}
