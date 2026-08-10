export interface FeatureFlags {
  readonly [key: string]: boolean;
  readonly dashboardAggregate: boolean;
  readonly brandSelector: boolean;
  readonly legalEntitySelector: boolean;
  readonly branchSelector: boolean;
  readonly menuList: boolean;
  readonly itemEditor: boolean;
  readonly priceEditor: boolean;
  readonly modifierEditor: boolean;
  readonly offersEditor: boolean;
  readonly loyalty: boolean;
  readonly customerList: boolean;
  readonly customerDetail: boolean;
  readonly blacklist: boolean;
  readonly ordersBoard: boolean;
  readonly orderDetail: boolean;
  readonly deliveryOrchestration: boolean;
  readonly complaints: boolean;
  readonly publicContentEditor: boolean;
  readonly brandsManagement: boolean;
  readonly inventory: boolean;
  readonly usersManagement: boolean;
  readonly rolesManagement: boolean;
  readonly scopesManagement: boolean;
  readonly hiringPostEditor: boolean;
  readonly applicationsList: boolean;
  readonly applicationDetail: boolean;
  readonly employeeList: boolean;
  readonly employeeDetail: boolean;
  readonly employeeForm: boolean;
  readonly payroll: boolean;
  readonly hireWorkflow: boolean;
  readonly terminationWorkflow: boolean;
  readonly hrRequests: boolean;
  readonly auditEvents: boolean;
  readonly securityEvents: boolean;
  readonly reports: boolean;
  readonly settings: boolean;
}

export const defaultFeatureFlags: FeatureFlags = Object.freeze({
  dashboardAggregate: false,
  brandSelector: false,
  legalEntitySelector: false,
  branchSelector: false,
  menuList: false,
  itemEditor: false,
  priceEditor: false,
  modifierEditor: false,
  offersEditor: false,
  loyalty: false,
  customerList: false,
  customerDetail: false,
  blacklist: false,
  ordersBoard: false,
  orderDetail: false,
  deliveryOrchestration: false,
  complaints: false,
  publicContentEditor: false,
  brandsManagement: false,
  inventory: false,
  usersManagement: false,
  rolesManagement: false,
  scopesManagement: false,
  hiringPostEditor: false,
  applicationsList: false,
  applicationDetail: false,
  employeeList: false,
  employeeDetail: false,
  employeeForm: false,
  payroll: false,
  hireWorkflow: false,
  terminationWorkflow: false,
  hrRequests: false,
  auditEvents: false,
  securityEvents: false,
  reports: false,
  settings: false,
});

/**
 * Routes in this allow-list have an end-to-end runtime loader which reads an
 * authoritative backend contract and maps loading/error/empty/success states.
 *
 * Keep this list deliberately explicit. A backend controller or a presentational
 * page alone is not enough to activate a route: the SPA adapter and runtime
 * loader must also exist.
 */
export const backendBackedFeatureFlags: FeatureFlags = Object.freeze({
  ...defaultFeatureFlags,
  dashboardAggregate: true,
  brandSelector: true,
  legalEntitySelector: true,
  branchSelector: true,
  menuList: true,
  itemEditor: true,
  priceEditor: true,
  customerList: true,
  ordersBoard: true,
  orderDetail: true,
  complaints: true,
  publicContentEditor: true,
  brandsManagement: true,
  usersManagement: true,
  rolesManagement: true,
  scopesManagement: true,
  hiringPostEditor: true,
  applicationsList: true,
  applicationDetail: true,
  employeeList: true,
  employeeDetail: true,
  employeeForm: true,
  hrRequests: true,
  auditEvents: true,
  securityEvents: true,
  settings: true,
});

/** Environment-owned local module activation. This never grants permission. */
export const developmentProfileFeatureFlags: FeatureFlags = Object.freeze({
  ...backendBackedFeatureFlags,
  modifierEditor: true,
});

export function enforceBackendBackedFeatureFlags(
  requested: Readonly<Record<string, boolean>>,
): FeatureFlags {
  return Object.freeze(
    Object.fromEntries(
      Object.keys(defaultFeatureFlags).map((key) => [
        key,
        requested[key] === true && developmentProfileFeatureFlags[key] === true,
      ]),
    ) as unknown as FeatureFlags,
  );
}

export function dashboardIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["dashboardAggregate"] === true;
}

export function menuListIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["menuList"] === true;
}

export function itemEditorIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["itemEditor"] === true;
}

export function priceEditorIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["priceEditor"] === true;
}

export function modifierEditorIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["modifierEditor"] === true;
}

export function offersEditorIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["offersEditor"] === true;
}

export function loyaltyIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["loyalty"] === true;
}

export function customerListIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["customerList"] === true;
}

export function customerDetailIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["customerDetail"] === true;
}

export function blacklistIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["blacklist"] === true;
}

export function ordersBoardIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["ordersBoard"] === true;
}

export function orderDetailIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["orderDetail"] === true;
}

export function deliveryOrchestrationIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["deliveryOrchestration"] === true;
}

export function complaintsIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["complaints"] === true;
}

export function publicContentEditorIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["publicContentEditor"] === true;
}

export function brandsManagementIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["brandsManagement"] === true;
}

export function inventoryIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["inventory"] === true;
}

export function usersManagementIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["usersManagement"] === true;
}

export function rolesManagementIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["rolesManagement"] === true;
}

export function scopesManagementIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["scopesManagement"] === true;
}

export function hiringPostEditorIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["hiringPostEditor"] === true;
}

export function applicationsListIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["applicationsList"] === true;
}

export function applicationDetailIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["applicationDetail"] === true;
}

export function employeeListIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["employeeList"] === true;
}

export function employeeDetailIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["employeeDetail"] === true;
}

export function employeeFormIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["employeeForm"] === true;
}

export function payrollIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["payroll"] === true;
}

export function hireWorkflowIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["hireWorkflow"] === true;
}

export function terminationWorkflowIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["terminationWorkflow"] === true;
}

export function hrRequestsIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["hrRequests"] === true;
}

export function auditEventsIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["auditEvents"] === true;
}

export function securityEventsIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["securityEvents"] === true;
}

export function reportsIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["reports"] === true;
}

export function settingsIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["settings"] === true;
}

export function branchSelectorIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["branchSelector"] === true;
}

export function legalEntitySelectorIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["legalEntitySelector"] === true;
}

export function brandSelectorIsEnabled(
  flags: Readonly<Record<string, boolean>>,
): boolean {
  return flags["brandSelector"] === true;
}
