import { extendedScopeQueryDimensions, type CurrentScope } from "@shared/scope/current-scope";

export type SettingsSectionCode =
  | "profile"
  | "notifications"
  | "sessions"
  | "company";

export interface SettingsSectionViewModel {
  readonly code: SettingsSectionCode;
  readonly operation: string | null;
  readonly readPermission: string | null;
  readonly managePermission: string | null;
  readonly enabled: boolean;
}

export const settingsSections: readonly SettingsSectionViewModel[] =
  Object.freeze([
    section("profile", "GET /api/v1/auth/session", null, null, true),
    section(
      "notifications",
      "GET /api/v1/notifications/templates",
      "notification.read",
      "notification.manage",
      true,
    ),
    section(
      "sessions",
      "POST /api/v1/auth/session/revoke-all",
      null,
      null,
      true,
    ),
    // No company-settings controller or OpenAPI operation exists yet.
    // Keep the requested panel explicit but non-functional.
    section("company", null, null, null, false),
  ]);

export function visibleSettingsSections(
  permissions: ReadonlySet<string>,
): readonly SettingsSectionViewModel[] {
  return settingsSections.filter(
    (item) =>
      item.enabled &&
      (item.readPermission === null || permissions.has(item.readPermission)),
  );
}

export function settingsSectionAccess(
  sectionCode: SettingsSectionCode,
  permissions: ReadonlySet<string>,
) {
  const item = settingsSections.find(({ code }) => code === sectionCode);
  if (item === undefined) throw new Error("Unknown settings section");
  return Object.freeze({
    mayRead:
      item.enabled &&
      (item.readPermission === null || permissions.has(item.readPermission)),
    mayManage:
      item.enabled &&
      item.managePermission !== null &&
      permissions.has(item.managePermission),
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
  endpoint: "GET /api/v1/auth/session",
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
  endpoint: null,
  enabled: false,
  status: "unavailable",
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
  currentSessionEndpoint: "GET /api/v1/auth/session",
  logoutEndpoint: "POST /api/v1/auth/logout",
  inventoryEndpoint: null,
  revocationEndpoint: "POST /api/v1/auth/session/revoke-all",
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
  readPermission: string | null,
  managePermission: string | null,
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
