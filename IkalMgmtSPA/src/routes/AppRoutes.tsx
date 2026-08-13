import { lazy, Suspense } from "react";
import type { LoginViewModel } from "@features/login";
import type { CurrentScope } from "@shared/scope/current-scope";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { AppErrorBoundary } from "@shared/errors/AppErrorBoundary";
import { SpaLink } from "@shared/ui/SpaLink";
import {
  customerIdFromPath,
  orderIdFromPath,
  menuIdFromPath,
  jobIdFromPath,
  applicationIdFromPath,
  employeeIdFromPath,
  employeeEditIdFromPath,
  resolveRoute,
} from "./route-config";

const FoundationPage = lazy(() => import("@features/foundation"));
const LoginPage = lazy(() => import("@features/login"));
const PasswordResetPage = lazy(() => import("@features/password-reset"));
const OtpPage = lazy(() => import("@features/otp"));
const DashboardPage = lazy(
  () => import("@features/dashboard/DashboardRuntimePage"),
);
const BrandSelectorPage = lazy(
  () => import("@features/brand-selector/BrandSelectorRuntimePage"),
);
const LegalEntitySelectorPage = lazy(
  () =>
    import("@features/legal-entity-selector/LegalEntitySelectorRuntimePage"),
);
const BranchSelectorPage = lazy(
  () => import("@features/branch-selector/BranchSelectorRuntimePage"),
);
const MenuListPage = lazy(
  () => import("@features/menu-list/MenuListRuntimePage"),
);
const MenuDetailPage = lazy(
  () => import("@features/menu-list/MenuDetailRuntimePage"),
);
const ItemEditorPage = lazy(
  () => import("@features/item-editor/ItemEditorRuntimePage"),
);
const PriceEditorPage = lazy(
  () => import("@features/price-editor/PriceEditorRuntimePage"),
);
const ModifierEditorPage = lazy(
  () => import("@features/modifier-editor/ModifierEditorRuntimePage"),
);
const CustomerListPage = lazy(
  () => import("@features/customer-list/CustomerListRuntimePage"),
);
const CustomerDetailPage = lazy(() => import("@features/customer-detail"));
const OrdersBoardPage = lazy(
  () => import("@features/orders-board/OrdersBoardRuntimePage"),
);
const OrderDetailPage = lazy(
  () => import("@features/order-detail/OrderDetailRuntimePage"),
);
const ComplaintsPage = lazy(
  () => import("@features/complaints/ComplaintsRuntimePage"),
);
const PublicContentPage = lazy(
  () => import("@features/content/ContentRuntimePage"),
);
const BrandsManagementPage = lazy(
  () => import("@features/brands-management/BrandsManagementRuntimePage"),
);
const UsersPage = lazy(() => import("@features/users/UsersRuntimePage"));
const RolesPage = lazy(() => import("@features/roles/RolesRuntimePage"));
const ScopesPage = lazy(() => import("@features/scopes/ScopesRuntimePage"));
const HiringPostEditorPage = lazy(
  () => import("@features/hiring-post-editor/HiringPostEditorRuntimePage"),
);
const ApplicationsListPage = lazy(
  () => import("@features/applications-list/ApplicationsListRuntimePage"),
);
const ApplicationDetailPage = lazy(
  () => import("@features/application-detail/ApplicationDetailRuntimePage"),
);
const EmployeeListPage = lazy(
  () => import("@features/employee-list/EmployeeListRuntimePage"),
);
const EmployeeDetailPage = lazy(
  () => import("@features/employee-detail/EmployeeDetailRuntimePage"),
);
const EmployeeFormPage = lazy(
  () => import("@features/employee-form/EmployeeFormRuntimePage"),
);
const HrRequestsPage = lazy(
  () => import("@features/hr-requests/HrRequestsRuntimePage"),
);
const AuditEventsPage = lazy(
  () => import("@features/audit-events/AuditEventsRuntimePage"),
);
const SecurityEventsPage = lazy(
  () => import("@features/security-events/SecurityEventsRuntimePage"),
);
const SettingsPage = lazy(
  () => import("@features/settings/SettingsRuntimePage"),
);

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

function LocalMvpUnavailable({ locale }: { readonly locale: "ar" | "en" }) {
  return (
    <p role="alert">
      {locale === "ar" ? "هذه الصفحة غير متاحة." : "This page is unavailable."}
    </p>
  );
}

export function AppRoutes({
  locale,
  onSessionRevoked,
  login,
  requestSaudiMobileOtp,
  requestPasswordReset,
  confirmPasswordReset,
  onPasswordResetCompleted,
  verifyWhatsAppOtp,
  currentScope,
  onChangeCurrentScope,
  session,
  dashboardEnabled,
  brandSelectorEnabled,
  legalEntitySelectorEnabled,
  branchSelectorEnabled,
  menuListEnabled,
  itemEditorEnabled,
  priceEditorEnabled,
  modifierEditorEnabled,
  customerListEnabled,
  customerDetailEnabled,
  ordersBoardEnabled,
  orderDetailEnabled,
  complaintsEnabled,
  publicContentEnabled,
  brandsManagementEnabled,
  usersEnabled,
  rolesEnabled,
  scopesEnabled,
  hiringPostEditorEnabled,
  applicationsListEnabled,
  applicationDetailEnabled,
  employeeListEnabled,
  employeeDetailEnabled,
  employeeFormEnabled,
  hrRequestsEnabled,
  auditEventsEnabled,
  securityEventsEnabled,
  settingsEnabled,
}: {
  readonly locale: "ar" | "en";
  readonly onSessionRevoked: () => Promise<void>;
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
  readonly onChangeCurrentScope: (scope: CurrentScope) => Promise<void>;
  readonly session: CurrentUserSession | null;
  readonly dashboardEnabled: boolean;
  readonly brandSelectorEnabled: boolean;
  readonly legalEntitySelectorEnabled: boolean;
  readonly branchSelectorEnabled: boolean;
  readonly menuListEnabled: boolean;
  readonly itemEditorEnabled: boolean;
  readonly priceEditorEnabled: boolean;
  readonly modifierEditorEnabled: boolean;
  readonly customerListEnabled: boolean;
  readonly customerDetailEnabled: boolean;
  readonly ordersBoardEnabled: boolean;
  readonly orderDetailEnabled: boolean;
  readonly complaintsEnabled: boolean;
  readonly publicContentEnabled: boolean;
  readonly brandsManagementEnabled: boolean;
  readonly usersEnabled: boolean;
  readonly rolesEnabled: boolean;
  readonly scopesEnabled: boolean;
  readonly hiringPostEditorEnabled: boolean;
  readonly applicationsListEnabled: boolean;
  readonly applicationDetailEnabled: boolean;
  readonly employeeListEnabled: boolean;
  readonly employeeDetailEnabled: boolean;
  readonly employeeFormEnabled: boolean;
  readonly hrRequestsEnabled: boolean;
  readonly auditEventsEnabled: boolean;
  readonly securityEventsEnabled: boolean;
  readonly settingsEnabled: boolean;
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
            <SpaLink href="/auth/password-reset">
              {locale === "ar"
                ? "متابعة إلى إعادة تعيين كلمة المرور"
                : "Continue to password reset"}
            </SpaLink>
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
            <BrandSelectorPage
              locale={locale}
              onChangeScope={onChangeCurrentScope}
              scope={currentScope}
              session={session}
            />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "legal-entity-selector" ? (
          legalEntitySelectorEnabled ? (
            <LegalEntitySelectorPage
              locale={locale}
              onChangeScope={onChangeCurrentScope}
              scope={currentScope}
              session={session}
            />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "branch-selector" ? (
          branchSelectorEnabled ? (
            <BranchSelectorPage
              locale={locale}
              onChangeScope={onChangeCurrentScope}
              scope={currentScope}
            />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "menu-list" ? (
          menuListEnabled ? (
            <MenuListPage
              locale={locale}
              scope={currentScope}
              session={session}
            />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "menu-detail" ? (
          menuListEnabled ? (
            <MenuDetailPage
              menuId={menuIdFromPath(window.location.pathname) ?? ""}
              locale={locale}
              scope={currentScope}
              session={session}
            />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "item-editor" ? (
          itemEditorEnabled ? (
            <ItemEditorPage
              itemId={window.location.pathname.split("/")[3] ?? ""}
              locale={locale}
              scope={currentScope}
              session={session}
            />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "price-editor" ? (
          priceEditorEnabled ? (
            <PriceEditorPage
              itemId={window.location.pathname.split("/")[3] ?? ""}
              locale={locale}
              scope={currentScope}
              session={session}
            />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "modifier-editor" ? (
          modifierEditorEnabled ? (
            <ModifierEditorPage
              locale={locale}
              scope={currentScope}
              session={session}
            />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "offers-editor" ? (
          <LocalMvpUnavailable locale={locale} />
        ) : route === "loyalty-settings" ? (
          <LocalMvpUnavailable locale={locale} />
        ) : route === "customer-list" ? (
          customerListEnabled ? (
            <CustomerListPage
              locale={locale}
              scope={currentScope}
              session={session}
            />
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
          <LocalMvpUnavailable locale={locale} />
        ) : route === "orders-board" ? (
          ordersBoardEnabled ? (
            <OrdersBoardPage
              locale={locale}
              scope={currentScope}
              session={session}
            />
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
              session={session}
            />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "settings" ? (
          settingsEnabled ? (
            <SettingsPage
              locale={locale}
              scope={currentScope}
              session={session}
              onSessionRevoked={onSessionRevoked}
            />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "reports" ? (
          <LocalMvpUnavailable locale={locale} />
        ) : route === "security-events" ? (
          securityEventsEnabled ? (
            <SecurityEventsPage
              locale={locale}
              scope={currentScope}
              session={session}
            />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "audit-events" ? (
          auditEventsEnabled ? (
            <AuditEventsPage locale={locale} scope={currentScope} />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "hr-requests" ? (
          hrRequestsEnabled ? (
            <HrRequestsPage
              locale={locale}
              scope={currentScope}
              session={session}
            />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "termination-workflow" ? (
          <LocalMvpUnavailable locale={locale} />
        ) : route === "hire-workflow" ? (
          <LocalMvpUnavailable locale={locale} />
        ) : route === "salary-profile" ? (
          <LocalMvpUnavailable locale={locale} />
        ) : route === "employee-form" ? (
          employeeFormEnabled ? (
            <EmployeeFormPage
              employeeId={
                employeeEditIdFromPath(window.location.pathname) ?? ""
              }
              locale={locale}
              scope={currentScope}
              session={session}
            />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "employee-detail" ? (
          employeeDetailEnabled ? (
            <EmployeeDetailPage
              employeeId={employeeIdFromPath(window.location.pathname) ?? ""}
              locale={locale}
              scope={currentScope}
              session={session}
            />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "employee-list" ? (
          employeeListEnabled ? (
            <EmployeeListPage
              locale={locale}
              scope={currentScope}
              session={session}
            />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "application-detail" ? (
          applicationDetailEnabled ? (
            <ApplicationDetailPage
              applicationId={
                applicationIdFromPath(window.location.pathname) ?? ""
              }
              locale={locale}
              scope={currentScope}
              session={session}
            />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "applications-list" ? (
          applicationsListEnabled ? (
            <ApplicationsListPage locale={locale} scope={currentScope} />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "hiring-post-editor" ? (
          hiringPostEditorEnabled ? (
            <HiringPostEditorPage
              jobId={jobIdFromPath(window.location.pathname) ?? ""}
              locale={locale}
              scope={currentScope}
              session={session}
            />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "scopes" ? (
          scopesEnabled ? (
            <ScopesPage
              locale={locale}
              scope={currentScope}
              session={session}
            />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "roles" ? (
          rolesEnabled ? (
            <RolesPage locale={locale} scope={currentScope} session={session} />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "users" ? (
          usersEnabled ? (
            <UsersPage locale={locale} scope={currentScope} session={session} />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "storage-locations" ? (
          <LocalMvpUnavailable locale={locale} />
        ) : route === "brands-management" ? (
          brandsManagementEnabled ? (
            <BrandsManagementPage
              locale={locale}
              scope={currentScope}
              session={session}
            />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "public-content" ? (
          publicContentEnabled ? (
            <PublicContentPage
              locale={locale}
              scope={currentScope}
              session={session}
            />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "complaints" ? (
          complaintsEnabled ? (
            <ComplaintsPage
              locale={locale}
              scope={currentScope}
              session={session}
            />
          ) : (
            <p role="alert">
              {locale === "ar"
                ? "هذه الصفحة غير متاحة."
                : "This page is unavailable."}
            </p>
          )
        ) : route === "delivery-board" ? (
          <LocalMvpUnavailable locale={locale} />
        ) : (
          <p role="alert">Page unavailable.</p>
        )}
      </Suspense>
    </AppErrorBoundary>
  );
}
