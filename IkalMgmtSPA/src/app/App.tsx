import { useEffect, useMemo, useRef, useState } from "react";
import { useLocation, useNavigate } from "react-router-dom";

import { AppProviders } from "./AppProviders";
import { useAppState } from "./state/app-state";
import { rehydrateCurrentScope } from "./state/rehydrate-current-scope";
import { AppRoutes } from "@routes/AppRoutes";
import { AuthenticatedShell } from "@shared/ui/shell/AuthenticatedShell";
import { applyDocumentLocale } from "@shared/localization/document-locale";
import { AuthClient } from "@shared/auth/auth-client";
import { HttpTransport } from "@shared/api/client/transport";
import {
  anonymousSessionStrategy,
  configureBrowserSessionStrategy,
} from "@shared/api/client/session-strategy";
import { testCookieAuthAdapter } from "@shared/auth/test-cookie-auth-adapter";
import { OidcPkceClient } from "@shared/auth/oidc-client";
import { loadOidcRuntimeConfig } from "@shared/auth/runtime-config";
import { environment } from "@shared/config/environment";
import { AuthShell } from "@shared/ui/shell/AuthShell";
import { isPublicRoute, matchRoute, resolveRoute } from "@routes/route-config";
import { configureRouterNavigation, navigateTo } from "@routes/navigation";
import { ProtectedRouteBoundary } from "@routes/ProtectedRouteBoundary";
import {
  firstPermittedRoute,
  routeAcceptsCurrentScope,
  routeIsPermitted,
} from "@routes/route-access";
import { accessChangedEvent } from "@shared/auth/access-events";
import { cancelActiveApiRequests } from "@shared/api/client/request";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { initializeCurrentScopeFromSession } from "@shared/scope/session-scope";
import type { AuthenticationPageState } from "@features/login";
import { navigateToLoginAfterPasswordReset } from "@shared/auth/auth-navigation-notice";
import { buildNavigationItems } from "@routes/navigation-catalog";
import {
  branchSelectorIsEnabled,
  brandSelectorIsEnabled,
  dashboardIsEnabled,
  legalEntitySelectorIsEnabled,
  menuListIsEnabled,
  itemEditorIsEnabled,
  priceEditorIsEnabled,
  modifierEditorIsEnabled,
  customerListIsEnabled,
  customerDetailIsEnabled,
  ordersBoardIsEnabled,
  orderDetailIsEnabled,
  complaintsIsEnabled,
  publicContentEditorIsEnabled,
  brandsManagementIsEnabled,
  legalEntitiesManagementIsEnabled,
  outletsManagementIsEnabled,
  kitchensManagementIsEnabled,
  usersManagementIsEnabled,
  rolesManagementIsEnabled,
  scopesManagementIsEnabled,
  hiringPostEditorIsEnabled,
  applicationsListIsEnabled,
  applicationDetailIsEnabled,
  employeeListIsEnabled,
  employeeDetailIsEnabled,
  employeeFormIsEnabled,
  hrRequestsIsEnabled,
  auditEventsIsEnabled,
  securityEventsIsEnabled,
  settingsIsEnabled,
  taxSimulatorIsEnabled,
  featureFlagsFromAvailableModules,
} from "@shared/config/feature-flags";
import { evictForSecurityEvent } from "@shared/api/cache-security";
import { Permission } from "@shared/permissions/permission-catalogue";
import { sessionHasPermission } from "@shared/permissions/permission-set";

type SessionResolution = "loading" | "authenticated" | "anonymous";

export function App() {
  const location = useLocation();
  const routerNavigate = useNavigate();
  const route = resolveRoute(location.pathname);
  const currentScope = useAppState((state) => state.currentScope);
  const selectedScopeIds = useAppState((state) => state.selectedScopeIds);
  const locale = useAppState((state) => state.locale);
  const navigationExpanded = useAppState((state) => state.navigationExpanded);
  const featureFlags = useAppState((state) => state.featureFlags);
  const dashboardEnabled = dashboardIsEnabled(featureFlags);
  const brandSelectorEnabled = brandSelectorIsEnabled(featureFlags);
  const legalEntitySelectorEnabled = legalEntitySelectorIsEnabled(featureFlags);
  const branchSelectorEnabled = branchSelectorIsEnabled(featureFlags);
  const menuListEnabled = menuListIsEnabled(featureFlags);
  const itemEditorEnabled = itemEditorIsEnabled(featureFlags);
  const priceEditorEnabled = priceEditorIsEnabled(featureFlags);
  const modifierEditorEnabled = modifierEditorIsEnabled(featureFlags);
  const customerListEnabled = customerListIsEnabled(featureFlags);
  const customerDetailEnabled = customerDetailIsEnabled(featureFlags);
  const ordersBoardEnabled = ordersBoardIsEnabled(featureFlags);
  const orderDetailEnabled = orderDetailIsEnabled(featureFlags);
  const complaintsEnabled = complaintsIsEnabled(featureFlags);
  const publicContentEnabled = publicContentEditorIsEnabled(featureFlags);
  const brandsManagementEnabled = brandsManagementIsEnabled(featureFlags);
  const legalEntitiesManagementEnabled =
    legalEntitiesManagementIsEnabled(featureFlags);
  const outletsManagementEnabled = outletsManagementIsEnabled(featureFlags);
  const kitchensManagementEnabled = kitchensManagementIsEnabled(featureFlags);
  const usersEnabled = usersManagementIsEnabled(featureFlags);
  const rolesEnabled = rolesManagementIsEnabled(featureFlags);
  const scopesEnabled = scopesManagementIsEnabled(featureFlags);
  const hiringPostEditorEnabled = hiringPostEditorIsEnabled(featureFlags);
  const applicationsListEnabled = applicationsListIsEnabled(featureFlags);
  const applicationDetailEnabled = applicationDetailIsEnabled(featureFlags);
  const employeeListEnabled = employeeListIsEnabled(featureFlags);
  const employeeDetailEnabled = employeeDetailIsEnabled(featureFlags);
  const employeeFormEnabled = employeeFormIsEnabled(featureFlags);
  const hrRequestsEnabled = hrRequestsIsEnabled(featureFlags);
  const auditEventsEnabled = auditEventsIsEnabled(featureFlags);
  const securityEventsEnabled = securityEventsIsEnabled(featureFlags);
  const settingsEnabled = settingsIsEnabled(featureFlags);
  const taxSimulatorEnabled = taxSimulatorIsEnabled(featureFlags);
  const setLocale = useAppState((state) => state.setLocale);
  const replaceFeatureFlags = useAppState((state) => state.replaceFeatureFlags);
  const resetForLogout = useAppState((state) => state.resetForLogout);
  const initializeCurrentScope = useAppState(
    (state) => state.initializeCurrentScope,
  );
  const changeCurrentScope = useAppState((state) => state.changeCurrentScope);
  const setNavigationExpanded = useAppState(
    (state) => state.setNavigationExpanded,
  );
  useEffect(() => {
    applyDocumentLocale(locale);
  }, [locale]);
  useEffect(() => {
    configureRouterNavigation((path, options) => {
      void routerNavigate(path, options);
    });
    return () => {
      configureRouterNavigation(null);
    };
  }, [routerNavigate]);
  const [oidcClient, setOidcClient] = useState<OidcPkceClient | null>(null);
  const authClient = useMemo(
    () =>
      new AuthClient(
        new HttpTransport({
          baseUrl: environment.apiBaseUrl,
          ...(environment.authMode === "test-adapter"
            ? { session: testCookieAuthAdapter }
            : oidcClient === null
              ? {}
              : { session: oidcClient.sessionStrategy }),
        }),
        () => useAppState.getState().locale,
      ),
    [oidcClient],
  );
  const [session, setSession] = useState<CurrentUserSession | null>(null);
  const [sessionResolution, setSessionResolution] =
    useState<SessionResolution>("loading");
  const [runtimeConfigReady, setRuntimeConfigReady] = useState(false);
  const [routeAtMount] = useState(() => route);
  const callbackRouteAtMount = routeAtMount === "auth-callback";
  const permissionSignature = useRef<string | null>(null);
  const scopeHydrationSignature = useRef<string | null>(null);
  const pendingReturnPath = useRef(`${location.pathname}${location.search}`);
  const navigationItems = useMemo(
    () => buildNavigationItems(featureFlags, session),
    [featureFlags, session],
  );
  const changeScopeAndNavigate = async (scope: CurrentScope) => {
    await changeCurrentScope(
      scope,
      session === null
        ? "/dashboard"
        : firstPermittedRoute(featureFlags, session, scope),
    );
  };
  useEffect(() => {
    if (environment.authMode !== "oidc") {
      configureBrowserSessionStrategy(testCookieAuthAdapter);
    }
    let active = true;
    void loadOidcRuntimeConfig(environment.apiBaseUrl)
      .then((config) => {
        if (active) {
          replaceFeatureFlags(
            featureFlagsFromAvailableModules(config.availableModules ?? []),
          );
          if (environment.authMode === "oidc") {
            const client = new OidcPkceClient(config);
            configureBrowserSessionStrategy(client.sessionStrategy);
            setOidcClient(client);
          }
          setRuntimeConfigReady(true);
        }
      })
      .catch((error: unknown) => {
        if (!active) return;
        console.error(
          "OIDC runtime configuration failed",
          error instanceof Error ? error.message : "unknown error",
        );
        setSessionResolution("anonymous");
        navigateTo("/auth/error");
      });
    return () => {
      active = false;
      configureBrowserSessionStrategy(anonymousSessionStrategy);
    };
  }, [replaceFeatureFlags]);
  useEffect(() => {
    if (environment.authMode !== "test-adapter") return;

    const controller = new AbortController();
    void authClient
      .loadSession(controller.signal)
      .then(({ data: session }) => {
        setSession(session);
        setSessionResolution("authenticated");
        initializeCurrentScopeFromSession(
          session,
          useAppState.getState().currentScope,
          initializeCurrentScope,
        );
      })
      .catch(async () => {
        if (controller.signal.aborted) return;
        setSession(null);
        setSessionResolution("anonymous");
        await resetForLogout();
      });

    return () => {
      controller.abort();
    };
  }, [authClient, initializeCurrentScope, resetForLogout]);
  useEffect(() => {
    if (environment.authMode !== "oidc" || oidcClient === null) return;
    const controller = new AbortController();
    if (!callbackRouteAtMount) {
      if (isPublicRoute(routeAtMount)) {
        queueMicrotask(() => {
          if (!controller.signal.aborted) setSessionResolution("anonymous");
        });
      } else {
        const returnPath = pendingReturnPath.current;
        navigateTo("/auth/in-progress");
        void oidcClient
          .beginAuthorization(returnPath, { prompt: "none" })
          .catch(() => {
            if (!controller.signal.aborted) {
              setSessionResolution("anonymous");
              navigateTo("/auth/login");
            }
          });
      }
      return () => {
        controller.abort();
      };
    }
    const callbackUrl = new URL(window.location.href);
    navigateTo("/auth/in-progress");
    void oidcClient
      .handleCallback(callbackUrl)
      .then(async (result) => {
        if (controller.signal.aborted) return;
        if (result.kind !== "authenticated") {
          setSessionResolution("anonymous");
          navigateTo(
            result.kind === "login-required"
              ? "/auth/login"
              : result.kind === "mfa-required"
                ? "/auth/mfa-required"
                : result.kind === "account-disabled"
                  ? "/auth/account-disabled"
                  : "/auth/error",
          );
          return;
        }
        const authoritativeSession = (
          await authClient.loadSession(controller.signal)
        ).data;
        if (authoritativeSession.status !== "ACTIVE") {
          oidcClient.clear();
          setSessionResolution("anonymous");
          navigateTo("/auth/account-disabled");
          return;
        }
        setSession(authoritativeSession);
        setSessionResolution("authenticated");
        initializeCurrentScopeFromSession(
          authoritativeSession,
          useAppState.getState().currentScope,
          initializeCurrentScope,
        );
        navigateTo(result.returnPath);
      })
      .catch(async () => {
        if (controller.signal.aborted) return;
        oidcClient.clear();
        setSession(null);
        setSessionResolution("anonymous");
        await resetForLogout();
        navigateTo("/auth/error");
      });
    return () => {
      controller.abort();
    };
  }, [
    authClient,
    callbackRouteAtMount,
    initializeCurrentScope,
    oidcClient,
    resetForLogout,
    routeAtMount,
  ]);
  useEffect(() => {
    return () => {
      void evictForSecurityEvent("route-exit");
    };
  }, [route]);
  useEffect(() => {
    if (session === null) {
      scopeHydrationSignature.current = null;
      return;
    }
    const hasChildScope =
      selectedScopeIds.legalEntityId !== null ||
      selectedScopeIds.brandId !== null ||
      selectedScopeIds.outletId !== null ||
      selectedScopeIds.kitchenId !== null;
    if (!hasChildScope) return;
    const signature = JSON.stringify([
      session.userId,
      selectedScopeIds.companyId,
      selectedScopeIds.legalEntityId,
      selectedScopeIds.brandId,
      selectedScopeIds.outletId,
      selectedScopeIds.kitchenId,
    ]);
    if (scopeHydrationSignature.current === signature) return;
    scopeHydrationSignature.current = signature;
    const controller = new AbortController();
    void rehydrateCurrentScope(
      locale,
      session,
      selectedScopeIds,
      controller.signal,
    )
      .then((scope) => {
        if (!controller.signal.aborted) initializeCurrentScope(scope);
      })
      .catch(() => {
        // Keep the persisted IDs for this refresh when the hierarchy service is
        // temporarily unavailable. Every scoped backend request remains
        // authorization-enforced, and a later selector visit revalidates them.
      });
    return () => {
      controller.abort();
    };
  }, [initializeCurrentScope, locale, selectedScopeIds, session]);
  useEffect(() => {
    if (session === null) {
      permissionSignature.current = null;
      return;
    }
    const next = JSON.stringify(
      [...session.effectivePermissions].sort((left, right) =>
        left.localeCompare(right),
      ),
    );
    if (
      permissionSignature.current !== null &&
      permissionSignature.current !== next
    ) {
      void evictForSecurityEvent("permission-refresh");
    }
    permissionSignature.current = next;
  }, [session]);
  useEffect(() => {
    const expireSession = () => {
      oidcClient?.clear();
      configureBrowserSessionStrategy(anonymousSessionStrategy);
      setSession(null);
      setSessionResolution("anonymous");
      void resetForLogout().finally(() => {
        navigateTo("/auth/session-revoked");
      });
    };
    window.addEventListener("ikal:session-expired", expireSession);
    return () => {
      window.removeEventListener("ikal:session-expired", expireSession);
    };
  }, [oidcClient, resetForLogout]);
  useEffect(() => {
    const refreshAccess = () => {
      const controller = new AbortController();
      cancelActiveApiRequests("access-change");
      void evictForSecurityEvent("permission-refresh")
        .then(() => authClient.loadSession(controller.signal))
        .then(({ data: refreshed }) => {
          if (refreshed.status !== "ACTIVE") {
            window.dispatchEvent(new Event("ikal:session-expired"));
            return;
          }
          setSession(refreshed);
          initializeCurrentScopeFromSession(
            refreshed,
            useAppState.getState().currentScope,
            initializeCurrentScope,
          );
        })
        .catch(() => {
          if (!controller.signal.aborted)
            window.dispatchEvent(new Event("ikal:session-expired"));
        });
      return controller;
    };
    let activeController: AbortController | null = null;
    const onAccessChanged = () => {
      activeController?.abort();
      activeController = refreshAccess();
    };
    window.addEventListener(accessChangedEvent, onAccessChanged);
    return () => {
      activeController?.abort();
      window.removeEventListener(accessChangedEvent, onAccessChanged);
    };
  }, [authClient, initializeCurrentScope]);
  useEffect(() => {
    if (!runtimeConfigReady || sessionResolution === "loading") return;
    const publicRoute = isPublicRoute(route);
    if (sessionResolution === "anonymous") {
      if (!publicRoute) {
        pendingReturnPath.current = `${location.pathname}${location.search}`;
        navigateTo("/auth/login");
      }
      return;
    }
    if (session !== null && (publicRoute || route === "foundation")) {
      const destination = firstPermittedRoute(
        featureFlags,
        session,
        currentScope,
      );
      if (location.pathname !== destination) navigateTo(destination);
    }
  }, [
    featureFlags,
    currentScope,
    location.pathname,
    location.search,
    route,
    runtimeConfigReady,
    session,
    sessionResolution,
  ]);
  useEffect(() => {
    if (
      !runtimeConfigReady ||
      sessionResolution !== "authenticated" ||
      session === null
    )
      return;
    const metadata = matchRoute(location.pathname);
    if (
      metadata !== null &&
      metadata.authentication === "authenticated" &&
      (!routeIsPermitted(metadata, session, featureFlags) ||
        !routeAcceptsCurrentScope(metadata, currentScope))
    ) {
      navigateTo(firstPermittedRoute(featureFlags, session, currentScope), {
        replace: true,
      });
    }
  }, [
    currentScope,
    featureFlags,
    location.pathname,
    runtimeConfigReady,
    session,
    sessionResolution,
  ]);
  const routes = (
    <AppRoutes
      currentScope={currentScope}
      onChangeCurrentScope={changeScopeAndNavigate}
      session={session}
      dashboardEnabled={dashboardEnabled}
      brandSelectorEnabled={brandSelectorEnabled}
      legalEntitySelectorEnabled={legalEntitySelectorEnabled}
      branchSelectorEnabled={branchSelectorEnabled}
      menuListEnabled={menuListEnabled}
      itemEditorEnabled={itemEditorEnabled}
      priceEditorEnabled={priceEditorEnabled}
      modifierEditorEnabled={modifierEditorEnabled}
      customerListEnabled={customerListEnabled}
      customerDetailEnabled={customerDetailEnabled}
      ordersBoardEnabled={ordersBoardEnabled}
      orderDetailEnabled={orderDetailEnabled}
      complaintsEnabled={complaintsEnabled}
      publicContentEnabled={publicContentEnabled}
      brandsManagementEnabled={brandsManagementEnabled}
      legalEntitiesManagementEnabled={legalEntitiesManagementEnabled}
      outletsManagementEnabled={outletsManagementEnabled}
      kitchensManagementEnabled={kitchensManagementEnabled}
      usersEnabled={usersEnabled}
      rolesEnabled={rolesEnabled}
      scopesEnabled={scopesEnabled}
      hiringPostEditorEnabled={hiringPostEditorEnabled}
      applicationsListEnabled={applicationsListEnabled}
      applicationDetailEnabled={applicationDetailEnabled}
      employeeListEnabled={employeeListEnabled}
      employeeDetailEnabled={employeeDetailEnabled}
      employeeFormEnabled={employeeFormEnabled}
      hrRequestsEnabled={hrRequestsEnabled}
      auditEventsEnabled={auditEventsEnabled}
      securityEventsEnabled={securityEventsEnabled}
      settingsEnabled={settingsEnabled}
      taxSimulatorEnabled={taxSimulatorEnabled}
      capabilities={featureFlags}
      locale={locale}
      onSessionRevoked={async () => {
        setSession(null);
        setSessionResolution("anonymous");
        await resetForLogout();
        navigateTo("/auth/login");
      }}
      beginAuthorization={async () => {
        if (oidcClient === null) {
          navigateTo("/auth/error");
          throw new Error("OIDC authorization is unavailable");
        }
        navigateTo("/auth/in-progress");
        await oidcClient.beginAuthorization(pendingReturnPath.current);
      }}
      authenticationState={authenticationStateForRoute(route)}
      requestPasswordReset={async (identifier) =>
        (await authClient.requestPasswordReset(identifier)).data
      }
      confirmPasswordReset={async (email, token, newPassword) =>
        (await authClient.confirmPasswordReset(email, token, newPassword)).data
      }
      onPasswordResetCompleted={navigateToLoginAfterPasswordReset}
    />
  );

  return (
    <AppProviders>
      {!runtimeConfigReady ||
      sessionResolution === "loading" ||
      (sessionResolution === "anonymous" && !isPublicRoute(route)) ||
      (sessionResolution === "authenticated" && isPublicRoute(route)) ? (
        <main aria-busy="true" className="app-shell" role="status">
          <p>
            {locale === "ar" ? "جارٍ التحقق من الجلسة…" : "Checking session…"}
          </p>
        </main>
      ) : isPublicRoute(route) ? (
        <AuthShell
          locale={locale}
          onToggleLocale={() => {
            setLocale(locale === "ar" ? "en" : "ar");
          }}
        >
          <ProtectedRouteBoundary
            capabilities={featureFlags}
            currentScope={currentScope}
            locale={locale}
            session={session}
            sessionResolution={sessionResolution}
          >
            {routes}
          </ProtectedRouteBoundary>
        </AuthShell>
      ) : (
        <AuthenticatedShell
          alertsEnabled={
            securityEventsEnabled &&
            sessionHasPermission(session, Permission.AuditSecurityRead)
          }
          alertsResolveEnabled={
            securityEventsEnabled &&
            sessionHasPermission(session, Permission.AuditSecurityResolve)
          }
          customersEnabled={customerListEnabled}
          dashboardEnabled={dashboardEnabled}
          menuEnabled={menuListEnabled}
          moreEnabled={settingsEnabled}
          ordersEnabled={ordersBoardEnabled}
          locale={locale}
          navigationExpanded={navigationExpanded}
          navigationItems={navigationItems}
          onToggleLocale={() => {
            setLocale(locale === "ar" ? "en" : "ar");
          }}
          onToggleNavigation={() => {
            setNavigationExpanded(!navigationExpanded);
          }}
          onLogout={async () => {
            const identityLogout = oidcClient?.endSessionUrl();
            try {
              await authClient.revokeSession();
            } catch {
              // Local cleanup and identity-provider logout still must complete.
            } finally {
              oidcClient?.clear();
              configureBrowserSessionStrategy(anonymousSessionStrategy);
              setSession(null);
              setSessionResolution("anonymous");
              await resetForLogout();
              if (identityLogout === undefined) navigateTo("/auth/login");
              else window.location.assign(identityLogout);
            }
          }}
          scope={currentScope}
        >
          <ProtectedRouteBoundary
            capabilities={featureFlags}
            currentScope={currentScope}
            locale={locale}
            session={session}
            sessionResolution={sessionResolution}
          >
            {routes}
          </ProtectedRouteBoundary>
        </AuthenticatedShell>
      )}
    </AppProviders>
  );
}

function authenticationStateForRoute(
  route: ReturnType<typeof resolveRoute>,
): AuthenticationPageState {
  const states = new Map<
    ReturnType<typeof resolveRoute>,
    AuthenticationPageState
  >([
    ["auth-callback", "authorization-in-progress"],
    ["auth-in-progress", "authorization-in-progress"],
    ["auth-mfa-required", "mfa-required"],
    ["auth-disabled", "account-disabled"],
    ["auth-revoked", "revoked-session"],
    ["auth-error", "authentication-error"],
  ]);
  return states.get(route) ?? "ready";
}
