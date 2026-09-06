import { useLocation } from "react-router-dom";
import type { AuthenticationPageState } from "@features/login";
import type { CurrentScope } from "@shared/scope/current-scope";
import type { CurrentUserSession } from "@shared/auth/auth-contracts";
import { FeatureModuleBoundary } from "./FeatureModuleBoundary";
import {
  customerIdFromPath,
  complaintIdFromPath,
  orderIdFromPath,
  menuIdFromPath,
  jobIdFromPath,
  applicationIdFromPath,
  employeeIdFromPath,
  employeeEditIdFromPath,
  salaryEmployeeIdFromPath,
  payrollRunIdFromPath,
  platformOrderIdFromPath,
  terminationIdFromPath,
  hrRequestIdFromPath,
  onboardingIdFromPath,
  itemIdFromPath,
  offerCampaignIdFromPath,
  purchaseOrderIdFromPath,
  goodsReceiptIdFromPath,
  wasteEventIdFromPath,
  attendanceRecordIdFromPath,
  attendanceShiftIdFromPath,
  attendanceCorrectionIdFromPath,
  accountingJournalIdFromPath,
  taxSubmissionIdFromPath,
  notificationTemplateIdFromPath,
  integrationResourceIdFromPath,
  kitchenIdFromPath,
  resolveRoute,
} from "./route-config";
import {
  attendanceIsEnabled,
  authPolicyIsEnabled,
  blacklistIsEnabled,
  deliveryOrchestrationIsEnabled,
  hireWorkflowIsEnabled,
  inventoryIsEnabled,
  loyaltyIsEnabled,
  offersEditorIsEnabled,
  reportsIsEnabled,
  purchasingIsEnabled,
  terminationWorkflowIsEnabled,
  wasteIsEnabled,
} from "@shared/config/feature-flags";
import {
  AccountingPage,
  ApplicationDetailPage,
  ApplicationsListPage,
  AttendancePage,
  AuditEventsPage,
  AuthPolicyPage,
  BrandsManagementPage,
  BlacklistPage,
  BrandSelectorPage,
  BranchSelectorPage,
  CashierOrderCreatePage,
  ComplaintsPage,
  ComplaintDetailPage,
  CustomerDetailPage,
  CustomerListPage,
  DashboardPage,
  DeliveryBoardPage,
  EmployeeDetailPage,
  EmployeeFormPage,
  EmployeeListPage,
  FoundationPage,
  HireWorkflowPage,
  HiringPostEditorPage,
  HiringPostListPage,
  HrRequestsPage,
  ItemEditorPage,
  InventoryPage,
  KitchensManagementPage,
  KitchenEditPage,
  LegalEntitiesManagementPage,
  LegalEntitySelectorPage,
  LoyaltySettingsPage,
  LoginPage,
  MenuDetailPage,
  MenuListPage,
  ModifierEditorPage,
  OffersEditorPage,
  OrderDetailPage,
  OrdersBoardPage,
  OutletsManagementPage,
  PasswordResetPage,
  PayrollPage,
  PlatformOrdersPage,
  PriceEditorPage,
  PublicContentPage,
  PurchasingPage,
  ReportsPage,
  RolesPage,
  ScopesPage,
  SecurityEventsPage,
  SettingsPage,
  TaxSimulatorPage,
  NotificationsPage,
  IntegrationsPage,
  TerminationWorkflowPage,
  UsersPage,
  WastePage,
} from "./lazy-feature-modules";

function LocalMvpUnavailable({ locale }: { readonly locale: "ar" | "en" }) {
  return (
    <p role="alert">
      {locale === "ar" ? "هذه الصفحة غير متاحة." : "This page is unavailable."}
    </p>
  );
}

function DedicatedDomainUnavailable({
  locale,
}: {
  readonly locale: "ar" | "en";
}) {
  return (
    <p role="alert">
      {locale === "ar"
        ? "تتطلب هذه الصفحة وحدة نطاق مخصصة، ولا يمكن استخدام واجهة CRUD العامة."
        : "This page requires its dedicated domain module; generic CRUD is disabled."}
    </p>
  );
}

export function AppRoutes({
  locale,
  onSessionRevoked,
  beginAuthorization,
  localLogin,
  authenticationState,
  requestPasswordReset,
  confirmPasswordReset,
  onPasswordResetCompleted,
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
  legalEntitiesManagementEnabled,
  outletsManagementEnabled,
  kitchensManagementEnabled,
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
  taxSimulatorEnabled,
  capabilities,
}: {
  readonly locale: "ar" | "en";
  readonly onSessionRevoked: () => Promise<void>;
  readonly beginAuthorization: () => Promise<void>;
  readonly localLogin?: (email: string, password: string) => Promise<void>;
  readonly authenticationState?: AuthenticationPageState;
  readonly requestPasswordReset: (identifier: string) => Promise<boolean>;
  readonly confirmPasswordReset: (
    email: string,
    token: string,
    newPassword: string,
  ) => Promise<boolean>;
  readonly onPasswordResetCompleted: () => void;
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
  readonly legalEntitiesManagementEnabled: boolean;
  readonly outletsManagementEnabled: boolean;
  readonly kitchensManagementEnabled: boolean;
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
  readonly taxSimulatorEnabled: boolean;
  readonly capabilities: Readonly<Record<string, boolean>>;
}) {
  const location = useLocation();
  const route = resolveRoute(location.pathname);
  const flags = capabilities;
  return (
    <FeatureModuleBoundary routeKey={route}>
      {[
        "login",
        "auth-callback",
        "auth-in-progress",
        "auth-mfa-required",
        "auth-disabled",
        "auth-revoked",
        "auth-error",
      ].includes(route) ? (
        <LoginPage
          beginAuthorization={beginAuthorization}
          {...(localLogin ? { localLogin } : {})}
          locale={locale}
          {...(authenticationState === undefined
            ? {}
            : { state: authenticationState })}
        />
      ) : route === "password-reset" ? (
        <PasswordResetPage
          confirmReset={confirmPasswordReset}
          locale={locale}
          onCompleted={onPasswordResetCompleted}
          requestReset={requestPasswordReset}
        />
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
            menuId={menuIdFromPath(location.pathname) ?? ""}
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
      ) : route === "item-editor" || route === "item-editor-create" ? (
        itemEditorEnabled ? (
          <ItemEditorPage
            itemId={itemIdFromPath(location.pathname) ?? ""}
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
            itemId={itemIdFromPath(location.pathname) ?? ""}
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
      ) : route === "offers-editor" ||
        route === "offer-campaign-create" ||
        route === "offer-campaign-detail" ? (
        offersEditorIsEnabled(flags) ? (
          <OffersEditorPage
            locale={locale}
            scope={currentScope}
            session={session}
            mode={
              route === "offers-editor"
                ? "list"
                : route === "offer-campaign-create"
                  ? "create"
                  : "detail"
            }
            campaignId={offerCampaignIdFromPath(location.pathname)}
          />
        ) : (
          <LocalMvpUnavailable locale={locale} />
        )
      ) : route === "loyalty-settings" ? (
        loyaltyIsEnabled(flags) ? (
          <LoyaltySettingsPage
            locale={locale}
            scope={currentScope}
            session={session}
          />
        ) : (
          <LocalMvpUnavailable locale={locale} />
        )
      ) : route === "customer-list" ? (
        customerListEnabled ? (
          <CustomerListPage
            customerDetailEnabled={customerDetailEnabled}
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
            customerId={customerIdFromPath(location.pathname) ?? ""}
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
      ) : route === "blacklist" ||
        route === "blacklist-create" ||
        route === "blacklist-detail" ||
        route === "blacklist-editor" ? (
        blacklistIsEnabled(flags) ? (
          <BlacklistPage
            locale={locale}
            scope={currentScope}
            session={session}
          />
        ) : (
          <LocalMvpUnavailable locale={locale} />
        )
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
      ) : route === "cashier-order-create" ? (
        ordersBoardEnabled ? (
          <CashierOrderCreatePage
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
            orderId={orderIdFromPath(location.pathname) ?? ""}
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
        reportsIsEnabled(flags) ? (
          <ReportsPage locale={locale} scope={currentScope} session={session} />
        ) : (
          <LocalMvpUnavailable locale={locale} />
        )
      ) : [
          "tax-simulator",
          "tax-codes",
          "tax-profiles",
          "tax-reports",
          "tax-invoices",
          "tax-submission-detail",
        ].includes(route) ? (
        taxSimulatorEnabled ? (
          <TaxSimulatorPage
            locale={locale}
            scope={currentScope}
            session={session}
            submissionId={taxSubmissionIdFromPath(location.pathname)}
            view={
              route === "tax-codes"
                ? "codes"
                : route === "tax-profiles"
                  ? "profiles"
                  : route === "tax-reports"
                    ? "reports"
                    : route === "tax-submission-detail"
                      ? "submission"
                      : "invoices"
            }
          />
        ) : (
          <LocalMvpUnavailable locale={locale} />
        )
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
          <AuditEventsPage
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
      ) : route === "hr-requests" || route === "hr-request-detail" ? (
        hrRequestsEnabled ? (
          <HrRequestsPage
            locale={locale}
            scope={currentScope}
            session={session}
            requestId={hrRequestIdFromPath(location.pathname)}
            view={route === "hr-request-detail" ? "detail" : "queue"}
          />
        ) : (
          <p role="alert">
            {locale === "ar"
              ? "هذه الصفحة غير متاحة."
              : "This page is unavailable."}
          </p>
        )
      ) : route === "termination-workflow" ||
        route === "termination-create" ||
        route === "termination-detail" ? (
        terminationWorkflowIsEnabled(flags) ? (
          <TerminationWorkflowPage
            terminationId={terminationIdFromPath(location.pathname)}
            locale={locale}
            scope={currentScope}
            session={session}
            view={
              route === "termination-create"
                ? "create"
                : route === "termination-detail"
                  ? "detail"
                  : "queue"
            }
          />
        ) : (
          <LocalMvpUnavailable locale={locale} />
        )
      ) : route === "hire-workflow" ||
        route === "onboarding-create" ||
        route === "onboarding-detail" ? (
        hireWorkflowIsEnabled(flags) ? (
          <HireWorkflowPage
            onboardingId={onboardingIdFromPath(location.pathname)}
            locale={locale}
            scope={currentScope}
            session={session}
            view={
              location.pathname === "/hr/onboarding/new"
                ? "create"
                : onboardingIdFromPath(location.pathname) !== null
                  ? "detail"
                  : "queue"
            }
          />
        ) : (
          <LocalMvpUnavailable locale={locale} />
        )
      ) : route === "salary-profile" ||
        route === "payroll-hub" ||
        route === "payroll-run-detail" ||
        route === "payroll-advances" ||
        route === "payroll-eos" ? (
        capabilities["payroll"] === true ? (
          <PayrollPage
            locale={locale}
            scope={currentScope}
            session={session}
            view={
              route === "salary-profile"
                ? "salary"
                : route === "payroll-run-detail"
                  ? "run-detail"
                  : route === "payroll-advances"
                    ? "advances"
                    : route === "payroll-eos"
                      ? "eos"
                      : "runs"
            }
            employeeId={salaryEmployeeIdFromPath(location.pathname)}
            runId={payrollRunIdFromPath(location.pathname)}
          />
        ) : (
          <LocalMvpUnavailable locale={locale} />
        )
      ) : route === "employee-form" ? (
        employeeFormEnabled ? (
          <EmployeeFormPage
            employeeId={employeeEditIdFromPath(location.pathname) ?? ""}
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
            employeeId={employeeIdFromPath(location.pathname) ?? ""}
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
            applicationId={applicationIdFromPath(location.pathname) ?? ""}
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
          <ApplicationsListPage
            locale={locale}
            scope={currentScope}
            session={session}
            detailRouteEnabled={applicationDetailEnabled}
          />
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
            jobId={jobIdFromPath(location.pathname) ?? ""}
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
          <ScopesPage locale={locale} scope={currentScope} session={session} />
        ) : (
          <p role="alert">
            {locale === "ar"
              ? "هذه الصفحة غير متاحة."
              : "This page is unavailable."}
          </p>
        )
      ) : route === "roles" ||
        route === "roles-create" ||
        route === "roles-detail" ||
        route === "roles-editor" ? (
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
        inventoryIsEnabled(flags) ? (
          <InventoryPage
            locale={locale}
            scope={currentScope}
            session={session}
          />
        ) : (
          <DedicatedDomainUnavailable locale={locale} />
        )
      ) : [
          "purchasing",
          "purchasing-suppliers",
          "purchase-orders",
          "purchase-order-create",
          "purchase-order-detail",
          "purchase-order-editor",
          "goods-receipt-create",
          "goods-receipts",
          "goods-receipt-detail",
        ].includes(route) ? (
        purchasingIsEnabled(flags) ? (
          <PurchasingPage
            locale={locale}
            resourceId={
              purchaseOrderIdFromPath(location.pathname) ??
              goodsReceiptIdFromPath(location.pathname)
            }
            scope={currentScope}
            session={session}
            view={
              route === "purchasing-suppliers"
                ? "suppliers"
                : route === "purchase-order-create" ||
                    route === "purchase-order-editor"
                  ? "order-editor"
                  : route === "purchase-order-detail"
                    ? "order-detail"
                    : route === "goods-receipt-create"
                      ? "receipt-editor"
                      : route === "goods-receipts"
                        ? "receipts"
                        : route === "goods-receipt-detail"
                          ? "receipt-detail"
                          : "queue"
            }
          />
        ) : (
          <DedicatedDomainUnavailable locale={locale} />
        )
      ) : ["waste", "waste-create", "waste-detail", "waste-editor"].includes(
          route,
        ) ? (
        wasteIsEnabled(flags) ? (
          <WastePage
            eventId={wasteEventIdFromPath(location.pathname)}
            locale={locale}
            scope={currentScope}
            session={session}
            view={
              route === "waste-create" || route === "waste-editor"
                ? "editor"
                : route === "waste-detail"
                  ? "detail"
                  : "queue"
            }
          />
        ) : (
          <DedicatedDomainUnavailable locale={locale} />
        )
      ) : [
          "accounting",
          "accounting-accounts",
          "accounting-account-create",
          "accounting-periods",
          "accounting-period-create",
          "accounting-journals",
          "accounting-journal-create",
          "accounting-journal-detail",
          "accounting-ledger",
          "accounting-reconciliation",
        ].includes(route) ? (
        capabilities["accounting"] === true ? (
          <AccountingPage
            locale={locale}
            scope={currentScope}
            session={session}
            journalId={accountingJournalIdFromPath(location.pathname)}
            view={
              route === "accounting-account-create"
                ? "account-editor"
                : route === "accounting-periods"
                  ? "periods"
                  : route === "accounting-period-create"
                    ? "period-editor"
                    : route === "accounting-journals"
                      ? "journals"
                      : route === "accounting-journal-create"
                        ? "journal-editor"
                        : route === "accounting-journal-detail"
                          ? "journal-detail"
                          : route === "accounting-ledger"
                            ? "ledger"
                            : route === "accounting-reconciliation"
                              ? "reconciliation"
                              : "accounts"
            }
          />
        ) : (
          <DedicatedDomainUnavailable locale={locale} />
        )
      ) : route === "notifications" ||
        route === "notification-templates" ||
        route === "notification-template-create" ||
        route === "notification-template-detail" ||
        route === "notification-template-editor" ||
        route === "notification-template-preview" ||
        route === "notification-send" ||
        route === "notification-history" ? (
        <NotificationsPage
          locale={locale}
          scope={currentScope}
          session={session}
          templateId={notificationTemplateIdFromPath(location.pathname)}
          view={
            route === "notification-templates"
              ? "templates"
              : route === "notification-template-create" ||
                  route === "notification-template-editor"
                ? "editor"
                : route === "notification-template-preview"
                  ? "preview"
                  : route === "notification-send"
                    ? "send"
                    : route === "notifications" ||
                        route === "notification-history"
                      ? "history"
                      : "template"
          }
        />
      ) : route === "integrations" ||
        route === "integration-accounts" ||
        route === "integration-providers" ||
        route === "integration-account-create" ||
        route === "integration-account-editor" ||
        route === "integration-health" ||
        route === "integration-outbox" ||
        route === "integration-outbox-detail" ||
        route === "integration-inbox" ||
        route === "integration-inbox-detail" ||
        route === "integration-faults" ? (
        <IntegrationsPage
          locale={locale}
          scope={currentScope}
          session={session}
          resourceId={integrationResourceIdFromPath(location.pathname)}
          view={
            route === "integration-providers"
              ? "providers"
              : route === "integration-account-create" ||
                  route === "integration-account-editor"
                ? "account-editor"
                : route === "integration-health"
                  ? "health"
                  : route === "integration-outbox-detail"
                    ? "outbox-detail"
                    : route === "integration-outbox"
                      ? "outbox"
                      : route === "integration-inbox-detail"
                        ? "inbox-detail"
                        : route === "integration-inbox"
                          ? "inbox"
                          : route === "integration-faults"
                            ? "faults"
                            : "accounts"
          }
        />
      ) : route === "platform-orders" ||
        route === "platform-order-detail" ||
        route === "platform-order-map" ||
        route === "platform-order-reprocess" ? (
        <PlatformOrdersPage
          locale={locale}
          scope={currentScope}
          session={session}
          platformOrderId={platformOrderIdFromPath(location.pathname)}
          view={
            route === "platform-order-detail"
              ? "detail"
              : route === "platform-order-map"
                ? "map"
                : route === "platform-order-reprocess"
                  ? "reprocess"
                  : "queue"
          }
        />
      ) : [
          "attendance",
          "attendance-records",
          "attendance-record-detail",
          "attendance-shifts",
          "attendance-shift-create",
          "attendance-shift-editor",
          "attendance-corrections",
          "attendance-correction-detail",
        ].includes(route) ? (
        attendanceIsEnabled(flags) ? (
          <AttendancePage
            locale={locale}
            scope={currentScope}
            session={session}
            shiftId={attendanceShiftIdFromPath(location.pathname)}
            recordId={attendanceRecordIdFromPath(location.pathname)}
            correctionId={attendanceCorrectionIdFromPath(location.pathname)}
            view={
              route === "attendance-shifts"
                ? "shifts"
                : route === "attendance-shift-create" ||
                    route === "attendance-shift-editor"
                  ? "shift-editor"
                  : route === "attendance-corrections"
                    ? "corrections"
                    : route === "attendance-correction-detail"
                      ? "correction-detail"
                      : route === "attendance-record-detail"
                        ? "record-detail"
                        : "records"
            }
          />
        ) : (
          <DedicatedDomainUnavailable locale={locale} />
        )
      ) : route === "auth-policy" ? (
        authPolicyIsEnabled(flags) ? (
          <AuthPolicyPage locale={locale} />
        ) : (
          <LocalMvpUnavailable locale={locale} />
        )
      ) : route === "job-list" ? (
        hiringPostEditorEnabled ? (
          <HiringPostListPage locale={locale} scope={currentScope} />
        ) : (
          <LocalMvpUnavailable locale={locale} />
        )
      ) : route === "job-create" ? (
        hiringPostEditorEnabled ? (
          <HiringPostEditorPage
            jobId="new"
            locale={locale}
            scope={currentScope}
            session={session}
          />
        ) : (
          <LocalMvpUnavailable locale={locale} />
        )
      ) : route === "delivery-board" ||
        route === "delivery-zones" ||
        route === "carrier-management" ||
        route === "delivery-detail" ? (
        deliveryOrchestrationIsEnabled(flags) ? (
          <DeliveryBoardPage
            locale={locale}
            scope={currentScope}
            session={session}
          />
        ) : (
          <LocalMvpUnavailable locale={locale} />
        )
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
      ) : route === "legal-entities-management" ? (
        legalEntitiesManagementEnabled ? (
          <LegalEntitiesManagementPage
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
      ) : route === "outlets-management" ? (
        outletsManagementEnabled ? (
          <OutletsManagementPage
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
      ) : route === "kitchens-management" || route === "kitchen-editor" ? (
        kitchensManagementEnabled ? (
          route === "kitchen-editor" ? (
            <KitchenEditPage
              kitchenId={kitchenIdFromPath(location.pathname) ?? ""}
              locale={locale}
              scope={currentScope}
              session={session}
            />
          ) : (
            <KitchensManagementPage
              locale={locale}
              scope={currentScope}
              session={session}
            />
          )
        ) : (
          <p role="alert">
            {locale === "ar"
              ? "هذه الصفحة غير متاحة."
              : "This page is unavailable."}
          </p>
        )
      ) : route === "ikal-content" ||
        route === "content-page-create" ||
        route === "content-page-detail" ||
        route === "content-page-editor" ||
        route === "content-banners" ||
        route === "content-faqs" ||
        route === "content-legal" ||
        route === "content-contact-messages" ||
        route === "content-contact-message-detail" ||
        route === "luqma-content" ? (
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
      ) : route === "complaint-detail" ? (
        complaintsEnabled ? (
          <ComplaintDetailPage
            complaintId={complaintIdFromPath(location.pathname) ?? ""}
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
      ) : (
        <p role="alert">Page unavailable.</p>
      )}
    </FeatureModuleBoundary>
  );
}
