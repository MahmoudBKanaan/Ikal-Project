import { useEffect, useMemo, useState } from "react";

import { AppProviders } from "./AppProviders";
import { useAppState } from "./state/app-state";
import { AppRoutes } from "@routes/AppRoutes";
import { AuthenticatedShell } from "@shared/ui/shell/AuthenticatedShell";
import { applyDocumentLocale } from "@shared/localization/document-locale";
import { AuthClient } from "@shared/auth/auth-client";
import { HttpTransport } from "@shared/api/client/transport";
import { environment } from "@shared/config/environment";
import { AuthShell } from "@shared/ui/shell/AuthShell";
import { isPublicRoute, resolveRoute } from "@routes/route-config";
import { bootstrapManagementSession } from "@shared/auth/session-bootstrap";
import { dispositionToLoginViewModel } from "@features/login";
import { navigateToLoginAfterPasswordReset } from "@shared/auth/auth-navigation-notice";
import {
  branchSelectorIsEnabled,
  brandSelectorIsEnabled,
  dashboardIsEnabled,
  legalEntitySelectorIsEnabled,
  menuListIsEnabled,
  itemEditorIsEnabled,
  priceEditorIsEnabled,
  modifierEditorIsEnabled,
  offersEditorIsEnabled,
  loyaltyIsEnabled,
  customerListIsEnabled,
  customerDetailIsEnabled,
  blacklistIsEnabled,
  ordersBoardIsEnabled,
  orderDetailIsEnabled,
} from "@shared/config/feature-flags";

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
  const offersEditorEnabled = offersEditorIsEnabled(featureFlags);
  const loyaltyEnabled = loyaltyIsEnabled(featureFlags);
  const customerListEnabled = customerListIsEnabled(featureFlags);
  const customerDetailEnabled = customerDetailIsEnabled(featureFlags);
  const blacklistEnabled = blacklistIsEnabled(featureFlags);
  const ordersBoardEnabled = ordersBoardIsEnabled(featureFlags);
  const orderDetailEnabled = orderDetailIsEnabled(featureFlags);
  const setLocale = useAppState((state) => state.setLocale);
  const setNavigationExpanded = useAppState(
    (state) => state.setNavigationExpanded,
  );
  useEffect(() => {
    applyDocumentLocale(locale);
  }, [locale]);
  const authClient = useMemo(
    () =>
      new AuthClient(
        new HttpTransport({ baseUrl: environment.apiBaseUrl }),
        () => locale,
      ),
    [locale],
  );
  const [route, setRoute] = useState(() =>
    resolveRoute(window.location.pathname),
  );
  useEffect(() => {
    const updateRoute = () => {
      setRoute(resolveRoute(window.location.pathname));
    };
    window.addEventListener("popstate", updateRoute);
    return () => {
      window.removeEventListener("popstate", updateRoute);
    };
  }, []);
  const routes = (
    <AppRoutes
      currentScope={currentScope}
      dashboardEnabled={dashboardEnabled}
      brandSelectorEnabled={brandSelectorEnabled}
      legalEntitySelectorEnabled={legalEntitySelectorEnabled}
      branchSelectorEnabled={branchSelectorEnabled}
      menuListEnabled={menuListEnabled}
      itemEditorEnabled={itemEditorEnabled}
      priceEditorEnabled={priceEditorEnabled}
      modifierEditorEnabled={modifierEditorEnabled}
      offersEditorEnabled={offersEditorEnabled}
      loyaltyEnabled={loyaltyEnabled}
      customerListEnabled={customerListEnabled}
      customerDetailEnabled={customerDetailEnabled}
      blacklistEnabled={blacklistEnabled}
      ordersBoardEnabled={ordersBoardEnabled}
      orderDetailEnabled={orderDetailEnabled}
      locale={locale}
      login={async (email, password) =>
        dispositionToLoginViewModel(
          await bootstrapManagementSession(
            await authClient.login(email, password),
            () => authClient.loadSession(),
          ),
        )
      }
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
        await bootstrapManagementSession(loginResult, () =>
          authClient.loadSession(),
        );
      }}
    />
  );

  return (
    <AppProviders>
      {isPublicRoute(route) ? (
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
          ordersEnabled={ordersBoardEnabled}
          locale={locale}
          navigationExpanded={navigationExpanded}
          onToggleLocale={() => {
            setLocale(locale === "ar" ? "en" : "ar");
          }}
          onToggleNavigation={() => {
            setNavigationExpanded(!navigationExpanded);
          }}
          scope={currentScope}
        >
          {routes}
        </AuthenticatedShell>
      )}
    </AppProviders>
  );
}
