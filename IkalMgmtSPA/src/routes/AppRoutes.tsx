import { lazy, Suspense } from "react";
import type { LoginViewModel } from "@features/login";
import type { CurrentScope } from "@shared/scope/current-scope";
import { AppErrorBoundary } from "@shared/errors/AppErrorBoundary";
import {
  customerIdFromPath,
  orderIdFromPath,
  resolveRoute,
} from "./route-config";

const FoundationPage = lazy(() => import("@features/foundation"));
const LoginPage = lazy(() => import("@features/login"));
const PasswordResetPage = lazy(() => import("@features/password-reset"));
const OtpPage = lazy(() => import("@features/otp"));
const DashboardPage = lazy(() => import("@features/dashboard"));
const BrandSelectorPage = lazy(() => import("@features/brand-selector"));
const LegalEntitySelectorPage = lazy(
  () => import("@features/legal-entity-selector"),
);
const BranchSelectorPage = lazy(() => import("@features/branch-selector"));
const MenuListPage = lazy(() => import("@features/menu-list"));
const MenuDetailPage = lazy(() => import("@features/menu-list/MenuDetailPage"));
const ItemEditorPage = lazy(() => import("@features/item-editor"));
const PriceEditorPage = lazy(() => import("@features/price-editor"));
const ModifierEditorPage = lazy(() => import("@features/modifier-editor"));
const OffersEditorPage = lazy(() => import("@features/offers-editor"));
const LoyaltySettingsPage = lazy(() => import("@features/loyalty-settings"));
const CustomerListPage = lazy(() => import("@features/customer-list"));
const CustomerDetailPage = lazy(() => import("@features/customer-detail"));
const BlacklistPage = lazy(() => import("@features/blacklist"));
const OrdersBoardPage = lazy(() => import("@features/orders-board"));
const OrderDetailPage = lazy(() => import("@features/order-detail"));

function RouteLoadingBoundary() {
  return (
    <div
      aria-busy="true"
      aria-live="polite"
      className="app-shell"
      role="status"
    >
      <p>Loading…</p>
    </div>
  );
}

export function AppRoutes({
  locale,
  login,
  requestSaudiMobileOtp,
  requestPasswordReset,
  confirmPasswordReset,
  onPasswordResetCompleted,
  verifyWhatsAppOtp,
  currentScope,
  dashboardEnabled,
  brandSelectorEnabled,
  legalEntitySelectorEnabled,
  branchSelectorEnabled,
  menuListEnabled,
  itemEditorEnabled,
  priceEditorEnabled,
  modifierEditorEnabled,
  offersEditorEnabled,
  loyaltyEnabled,
  customerListEnabled,
  customerDetailEnabled,
  blacklistEnabled,
  ordersBoardEnabled,
  orderDetailEnabled,
}: {
  readonly locale: "ar" | "en";
  readonly login: (email: string, password: string) => Promise<LoginViewModel>;
  readonly requestSaudiMobileOtp: (phone: string) => Promise<unknown>;
  readonly requestPasswordReset: (identifier: string) => Promise<boolean>;
  readonly confirmPasswordReset: (
    token: string,
    newPassword: string,
  ) => Promise<boolean>;
  readonly onPasswordResetCompleted: () => void;
  readonly verifyWhatsAppOtp: (
    verificationId: string,
    otp: string,
  ) => Promise<void>;
  readonly currentScope: CurrentScope;
  readonly dashboardEnabled: boolean;
  readonly brandSelectorEnabled: boolean;
  readonly legalEntitySelectorEnabled: boolean;
  readonly branchSelectorEnabled: boolean;
  readonly menuListEnabled: boolean;
  readonly itemEditorEnabled: boolean;
  readonly priceEditorEnabled: boolean;
  readonly modifierEditorEnabled: boolean;
  readonly offersEditorEnabled: boolean;
  readonly loyaltyEnabled: boolean;
  readonly customerListEnabled: boolean;
  readonly customerDetailEnabled: boolean;
  readonly blacklistEnabled: boolean;
  readonly ordersBoardEnabled: boolean;
  readonly orderDetailEnabled: boolean;
}) {
  const route = resolveRoute(window.location.pathname);
  return (
    <AppErrorBoundary scope="route">
      <Suspense fallback={<RouteLoadingBoundary />}>
        {route === "login" ? (
          <LoginPage
            locale={locale}
            login={login}
            requestSaudiMobileOtp={requestSaudiMobileOtp}
          />
        ) : route === "otp" ? (
          <OtpPage
            locale={locale}
            requestChallenge={requestSaudiMobileOtp}
            verifyChallenge={verifyWhatsAppOtp}
          />
        ) : route === "password-reset" ? (
          <PasswordResetPage
            confirmReset={confirmPasswordReset}
            locale={locale}
            onCompleted={onPasswordResetCompleted}
            requestReset={requestPasswordReset}
          />
        ) : route === "forgot-password" ? (
          <p role="status">
            <a href="/auth/password-reset">
              {locale === "ar"
                ? "متابعة إلى إعادة تعيين كلمة المرور"
                : "Continue to password reset"}
            </a>
          </p>
        ) : route === "foundation" ? (
          <FoundationPage />
        ) : route === "dashboard" ? (
          dashboardEnabled ? (
            <DashboardPage locale={locale} scope={currentScope} />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "brand-selector" ? (
          brandSelectorEnabled ? (
            <BrandSelectorPage locale={locale} scope={currentScope} />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "legal-entity-selector" ? (
          legalEntitySelectorEnabled ? (
            <LegalEntitySelectorPage locale={locale} scope={currentScope} />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "branch-selector" ? (
          branchSelectorEnabled ? (
            <BranchSelectorPage locale={locale} scope={currentScope} />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "menu-list" ? (
          menuListEnabled ? (
            <MenuListPage locale={locale} scope={currentScope} />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "menu-detail" ? (
          menuListEnabled ? (
            <MenuDetailPage locale={locale} scope={currentScope} />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "item-editor" ? (
          itemEditorEnabled ? (
            <ItemEditorPage locale={locale} scope={currentScope} />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "price-editor" ? (
          priceEditorEnabled ? (
            <PriceEditorPage locale={locale} scope={currentScope} />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "modifier-editor" ? (
          modifierEditorEnabled ? (
            <ModifierEditorPage locale={locale} scope={currentScope} />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "offers-editor" ? (
          offersEditorEnabled ? (
            <OffersEditorPage locale={locale} scope={currentScope} />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "loyalty-settings" ? (
          loyaltyEnabled ? (
            <LoyaltySettingsPage locale={locale} scope={currentScope} />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "customer-list" ? (
          customerListEnabled ? (
            <CustomerListPage locale={locale} scope={currentScope} />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "customer-detail" ? (
          customerDetailEnabled ? (
            <CustomerDetailPage
              customerId={customerIdFromPath(window.location.pathname) ?? ""}
              locale={locale}
              scope={currentScope}
            />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "blacklist" ? (
          blacklistEnabled ? (
            <BlacklistPage locale={locale} scope={currentScope} />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "orders-board" ? (
          ordersBoardEnabled ? (
            <OrdersBoardPage locale={locale} scope={currentScope} />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "order-detail" ? (
          orderDetailEnabled ? (
            <OrderDetailPage
              locale={locale}
              orderId={orderIdFromPath(window.location.pathname) ?? ""}
              scope={currentScope}
            />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : (
          <p role="alert">Page unavailable.</p>
        )}
      </Suspense>
    </AppErrorBoundary>
  );
}
