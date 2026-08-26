import { generatedOperationDescriptor } from "@shared/api/adapters/generated-operations";
import {
  Permission,
  type PermissionCode,
} from "@shared/permissions/permission-catalogue";
import {
  extendedScopeQueryDimensions,
  type CurrentScope,
} from "@shared/scope/current-scope";

export type SettingsSectionCode =
  | "profile"
  | "company"
  | "notifications"
  | "identity"
  | "providerHealth"
  | "integrations"
  | "printers";

export interface SettingsSectionViewModel {
  readonly code: SettingsSectionCode;
  readonly operation: string | null;
  readonly readPermission: PermissionCode | null;
  readonly managePermission: PermissionCode | null;
  readonly enabled: boolean;
}

export const settingsSections: readonly SettingsSectionViewModel[] =
  Object.freeze([
    section(
      "profile",
      generatedOperationDescriptor("current"),
      null,
      null,
      true,
    ),
    section(
      "company",
      generatedOperationDescriptor("company"),
      Permission.OrganizationRead,
      Permission.OrganizationManage,
      true,
    ),
    section(
      "notifications",
      generatedOperationDescriptor("searchNotificationTemplates"),
      Permission.NotificationRead,
      Permission.NotificationManage,
      true,
    ),
    section(
      "identity",
      generatedOperationDescriptor("authPolicy"),
      Permission.SecurityRead,
      null,
      true,
    ),
    section(
      "providerHealth",
      generatedOperationDescriptor("getIntegrationProviderHealth"),
      Permission.IntegrationRead,
      null,
      true,
    ),
    section(
      "integrations",
      generatedOperationDescriptor("searchIntegrationAccounts"),
      Permission.IntegrationRead,
      Permission.IntegrationManage,
      true,
    ),
    section(
      "printers",
      null,
      Permission.ConfigRead,
      Permission.ConfigManage,
      true,
    ),
  ]);

export function visibleSettingsSections(
  permissions: ReadonlySet<string>,
): readonly SettingsSectionViewModel[] {
  return settingsSections.filter(
    (item) => settingsSectionAccess(item.code, permissions).mayRead,
  );
}

export function settingsSectionAccess(
  sectionCode: SettingsSectionCode,
  permissions: ReadonlySet<string>,
) {
  const item = settingsSections.find(({ code }) => code === sectionCode);
  if (item === undefined) throw new Error("Unknown settings section");
  const companyRead =
    sectionCode === "company" &&
    (permissions.has(Permission.OrganizationDepartmentRead) ||
      permissions.has(Permission.AccountingCostCenterRead));
  const companyManage =
    sectionCode === "company" &&
    (permissions.has(Permission.OrganizationDepartmentManage) ||
      permissions.has(Permission.AccountingCostCenterManage));
  const integrationManage =
    (sectionCode === "providerHealth" || sectionCode === "integrations") &&
    permissions.has(Permission.IntegrationManage);
  const printerManage =
    sectionCode === "printers" && permissions.has(Permission.KitchenManage);
  return Object.freeze({
    mayRead:
      item.enabled &&
      (item.readPermission === null ||
        permissions.has(item.readPermission) ||
        (item.managePermission !== null &&
          permissions.has(item.managePermission)) ||
        companyRead ||
        integrationManage ||
        printerManage),
    mayManage:
      item.enabled &&
      ((item.managePermission !== null &&
        permissions.has(item.managePermission)) ||
        companyManage ||
        printerManage),
  });
}

export function settingsQueryKey(
  scope: CurrentScope,
  sectionCode: SettingsSectionCode,
) {
  return [
    "settings",
    sectionCode,
    scope.company?.id ?? null,
    scope.legalEntity?.id ?? null,
    scope.brand?.id ?? null,
    scope.outlet?.id ?? null,
    scope.kitchen?.id ?? null,
    ...extendedScopeQueryDimensions(scope),
  ] as const;
}

export const settingsScopePolicy = Object.freeze({
  cacheIncludesCompleteScope: true,
  backendAuthorizationFinal: true,
  cancelInFlightOnChange: true,
  clearQueriesOnChange: true,
  closeDetailOnChange: true,
  returnToValidRouteOnChange: true,
  persistentSensitiveCache: false,
});

export const settingsDisplayPolicy = Object.freeze({
  desktop: "responsive-card-grid",
  tablet: "two-column-cards",
  mobile: "stacked-cards",
  equivalentFieldsAndActions: true,
  hoverOnlyBehavior: false,
  minimumTouchTarget: 44,
  identifiers: "bdi",
  timeZone: "Asia/Riyadh",
  currency: "backend-code-and-exact-value-only",
  currentProjectionHasTimeOrMoney: false,
  clientFinancialCalculations: false,
});

export const settingsPrivacyPolicy = Object.freeze({
  secretsVisible: false,
  rawTokensVisible: false,
  productionCredentialsVisible: false,
  sensitiveValuesInUrl: false,
  sensitivePersistentStorage: false,
  persistentSensitiveQueryCache: false,
  logs: false,
  analytics: false,
  screenshotsContainRealSensitiveSettings: false,
  fixturesContainRealSensitiveSettings: false,
  clearOn: [
    "logout",
    "terminal-session-failure",
    "permission-loss",
    "scope-change",
    "route-exit",
  ],
});

export const currentUserSettingsContract = Object.freeze({
  endpoint: generatedOperationDescriptor("current"),
  exposes: [
    "userId",
    "ikalCompanyId",
    "userType",
    "status",
    "mfaEnabled",
    "effectivePermissions",
    "resolvedScopes",
  ],
  credentialMaterial: false,
  createEndpointRequired: false,
});

export const integrationHealthPolicy = Object.freeze({
  endpoint: generatedOperationDescriptor("getIntegrationProviderHealth"),
  enabled: true,
  status: "server-authoritative",
  secretsVisible: false,
  tokensVisible: false,
  senderCredentialsVisible: false,
  providerKeysVisible: false,
});

export const settingsLanguagePolicy = Object.freeze({
  preference: "safe-local",
  updatesHtmlLang: true,
  updatesHtmlDir: true,
  cancelsLocaleRequests: true,
  invalidatesLocalizedQueries: true,
  logoutRequired: false,
});

export const settingsSessionPolicy = Object.freeze({
  currentSessionEndpoint: generatedOperationDescriptor("current"),
  logoutEndpoint: generatedOperationDescriptor("logout_1"),
  inventoryEndpoint: null,
  revocationEndpoint: generatedOperationDescriptor("revokeAll"),
  logoutClearsQueries: true,
  logoutClearsSensitiveRuntimeState: true,
  logoutClearsSignedUrls: true,
  logoutClearsServiceWorkers: true,
  logoutClearsSensitiveCaches: true,
  logoutActionEnabledInSettings: true,
});

export const unavailableSettingsPolicy = Object.freeze({
  hiddenOrExplicitlyLabeled: true,
  postMvpFunctionalControls: false,
  unavailableMutations: false,
  fakeIntegrationHealth: false,
});

export type SettingsState =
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
  | { readonly kind: "success" };

function section(
  code: SettingsSectionCode,
  operation: string | null,
  readPermission: PermissionCode | null,
  managePermission: PermissionCode | null,
  enabled: boolean,
): SettingsSectionViewModel {
  return Object.freeze({
    code,
    operation,
    readPermission,
    managePermission,
    enabled,
  });
}
