import { useEffect, useMemo, useRef, useState } from "react";

import { AppProviders } from "./AppProviders";
import { useAppState } from "./state/app-state";
import { AppRoutes } from "@routes/AppRoutes";
import { AuthenticatedShell } from "@shared/ui/shell/AuthenticatedShell";
import { applyDocumentLocale } from "@shared/localization/document-locale";
import { AuthClient } from "@shared/auth/auth-client";
import { HttpTransport } from "@shared/api/client/transport";
import { cookieSessionStrategy } from "@shared/api/client/session-strategy";
import { environment } from "@shared/config/environment";
import { AuthShell } from "@shared/ui/shell/AuthShell";
import { isPublicRoute, resolveRoute } from "@routes/route-config";
import { navigateTo } from "@routes/navigation";
import { bootstrapManagementSession } from "@shared/auth/session-bootstrap";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import type { CurrentScope } from "@shared/scope/current-scope";
import { dispositionToLoginViewModel } from "@features/login";
import { navigateToLoginAfterPasswordReset } from "@shared/auth/auth-navigation-notice";
import { EnvironmentBanner } from "@shared/ui/EnvironmentBanner";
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
  developmentProfileFeatureFlags,
} from "@shared/config/feature-flags";
import { evictForSecurityEvent } from "@shared/api/cache-security";

type SessionResolution = "loading" | "authenticated" | "anonymous";

export function App() {
  const currentScope = useAppState((state) => state.currentScope);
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
  const authClient = useMemo(
    () =>
      new AuthClient(
        new HttpTransport({
          baseUrl: environment.apiBaseUrl,
          ...(environment.authMode === "local-cookie"
            ? { session: cookieSessionStrategy }
            : {}),
        }),
        () => locale,
      ),
    [locale],
  );
  const [route, setRoute] = useState(() =>
    resolveRoute(window.location.pathname),
  );
  const [session, setSession] = useState<CurrentUserSession | null>(null);
  const [sessionResolution, setSessionResolution] = useState<SessionResolution>(
    () =>
      environment.authMode === "local-cookie"
        ? "loading"
        : isPublicRoute(resolveRoute(window.location.pathname))
          ? "anonymous"
          : "authenticated",
  );
  const permissionSignature = useRef<string | null>(null);
  const developmentProfile = ["local", "development"].includes(
    environment.appEnvironment,
  );
  const navigationItems = useMemo(
    () => buildNavigationItems(featureFlags, session),
    [featureFlags, session],
  );
  const changeScopeAndNavigate = async (scope: CurrentScope) => {
    await changeCurrentScope(
      scope,
      session === null
        ? "/dashboard"
        : firstPermittedOperationalPath(featureFlags, session),
    );
  };
  useEffect(() => {
    if (environment.authMode !== "local-cookie") {
      return;
    }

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
        if (developmentProfile) {
          replaceFeatureFlags(developmentProfileFeatureFlags);
        }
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
  }, [
    authClient,
    developmentProfile,
    initializeCurrentScope,
    replaceFeatureFlags,
    resetForLogout,
  ]);
  useEffect(() => {
    const updateRoute = () => {
      const nextRoute = resolveRoute(window.location.pathname);
      setRoute(nextRoute);
      if (environment.authMode === "disabled") {
        setSessionResolution(
          isPublicRoute(nextRoute) ? "anonymous" : "authenticated",
        );
      }
    };
    window.addEventListener("popstate", updateRoute);
    return () => {
      window.removeEventListener("popstate", updateRoute);
    };
  }, []);
  useEffect(() => {
    return () => {
      void evictForSecurityEvent("route-exit");
    };
  }, [route]);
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
      setSession(null);
      setSessionResolution("anonymous");
      void resetForLogout().finally(() => {
        navigateTo("/auth/login");
      });
    };
    window.addEventListener("ikal:session-expired", expireSession);
    return () => {
      window.removeEventListener("ikal:session-expired", expireSession);
    };
  }, [resetForLogout]);
  useEffect(() => {
    if (sessionResolution === "loading") return;
    const publicRoute = isPublicRoute(route);
    if (sessionResolution === "anonymous") {
      if (!publicRoute) navigateTo("/auth/login");
      return;
    }
    if (session !== null && (publicRoute || route === "foundation")) {
      const destination = firstPermittedOperationalPath(featureFlags, session);
      if (window.location.pathname !== destination) navigateTo(destination);
    }
  }, [featureFlags, route, session, sessionResolution]);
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
      locale={locale}
      onSessionRevoked={async () => {
        setSession(null);
        setSessionResolution("anonymous");
        await resetForLogout();
        navigateTo("/auth/login");
      }}
      login={async (email, password) => {
        const viewModel = dispositionToLoginViewModel(
          await bootstrapManagementSession(
            await authClient.login(email, password),
            () => authClient.loadSession(),
            (session) => {
              setSession(session);
              setSessionResolution("authenticated");
              initializeCurrentScopeFromSession(
                session,
                currentScope,
                initializeCurrentScope,
              );
              if (developmentProfile) {
                replaceFeatureFlags(developmentProfileFeatureFlags);
              }
            },
          ),
        );
        if (viewModel.nextStep === "management-session") {
          navigateTo("/");
        }
        return viewModel;
      }}
      requestSaudiMobileOtp={async (phone) =>
        (await authClient.requestWhatsAppOtp(phone)).data
      }
      requestPasswordReset={async (identifier) =>
        (await authClient.requestPasswordReset(identifier)).data
      }
      confirmPasswordReset={async (token, newPassword) =>
        (await authClient.confirmPasswordReset(token, newPassword)).data
      }
      onPasswordResetCompleted={navigateToLoginAfterPasswordReset}
      verifyWhatsAppOtp={async (verificationId, otp) => {
        const loginResult = await authClient.verifyWhatsAppOtp(
          verificationId,
          otp,
        );
        await bootstrapManagementSession(
          loginResult,
          () => authClient.loadSession(),
          (session) => {
            setSession(session);
            setSessionResolution("authenticated");
            initializeCurrentScopeFromSession(
              session,
              currentScope,
              initializeCurrentScope,
            );
            if (developmentProfile) {
              replaceFeatureFlags(developmentProfileFeatureFlags);
            }
          },
        );
      }}
    />
  );

  return (
    <AppProviders>
      <EnvironmentBanner />
      {sessionResolution === "loading" ||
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
          {routes}
        </AuthShell>
      ) : (
        <AuthenticatedShell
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
            try {
              await authClient.logout();
            } finally {
              setSession(null);
              setSessionResolution("anonymous");
              await resetForLogout();
              navigateTo("/auth/login");
            }
          }}
          scope={currentScope}
        >
          {routes}
        </AuthenticatedShell>
      )}
    </AppProviders>
  );
}

function firstPermittedOperationalPath(
  featureFlags: Readonly<Record<string, boolean>>,
  session: CurrentUserSession,
): string {
  const developmentProfile = ["local", "development"].includes(
    environment.appEnvironment,
  );
  const effectiveFlags = developmentProfile
    ? developmentProfileFeatureFlags
    : featureFlags;
  return buildNavigationItems(effectiveFlags, session)[0]?.path ?? "/";
}

function initializeCurrentScopeFromSession(
  session: CurrentUserSession,
  currentScope: CurrentScope,
  initialize: (scope: CurrentScope) => void,
): void {
  if (currentScope.company !== null) return;
  const companyGrant = session.resolvedScopes.find(
    (scope) =>
      scope.type === "IKAL_COMPANY" &&
      scope.resourceId === session.ikalCompanyId,
  );
  if (companyGrant === undefined) return;
  initialize({
    // Until the session contract exposes a localized company label, display the
    // authoritative backend identifier instead of inventing frontend data.
    company: { id: session.ikalCompanyId, label: session.ikalCompanyId },
    legalEntity: null,
    brand: null,
    outlet: null,
    kitchen: null,
    department: null,
    salesChannel: null,
    self: null,
  });
}
