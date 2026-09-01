import { lazy } from "react";

export const FoundationPage = lazy(() => import("@features/foundation"));
export const LoginPage = lazy(() => import("@features/login"));
export const PasswordResetPage = lazy(() => import("@features/password-reset"));
export const DashboardPage = lazy(
  () => import("@features/dashboard/DashboardRuntimePage"),
);
export const BrandSelectorPage = lazy(
  () => import("@features/brand-selector/BrandSelectorRuntimePage"),
);
export const LegalEntitySelectorPage = lazy(
  () =>
    import("@features/legal-entity-selector/LegalEntitySelectorRuntimePage"),
);
export const BranchSelectorPage = lazy(
  () => import("@features/branch-selector/BranchSelectorRuntimePage"),
);
export const MenuListPage = lazy(
  () => import("@features/menu-list/MenuListRuntimePage"),
);
export const MenuDetailPage = lazy(
  () => import("@features/menu-list/MenuDetailRuntimePage"),
);
export const ItemEditorPage = lazy(
  () => import("@features/item-editor/ItemEditorRuntimePage"),
);
export const PriceEditorPage = lazy(
  () => import("@features/price-editor/PriceEditorRuntimePage"),
);
export const ModifierEditorPage = lazy(
  () => import("@features/modifier-editor/ModifierEditorRuntimePage"),
);
export const OffersEditorPage = lazy(
  () => import("@features/offers-editor/OffersEditorRuntimePage"),
);
export const LoyaltySettingsPage = lazy(
  () => import("@features/loyalty-settings/LoyaltySettingsRuntimePage"),
);
export const CustomerListPage = lazy(
  () => import("@features/customer-list/CustomerListRuntimePage"),
);
export const CustomerDetailPage = lazy(
  () => import("@features/customer-detail/CustomerDetailRuntimePage"),
);
export const BlacklistPage = lazy(
  () => import("@features/blacklist/BlacklistRuntimePage"),
);
export const OrdersBoardPage = lazy(
  () => import("@features/orders-board/OrdersBoardRuntimePage"),
);
export const CashierOrderCreatePage = lazy(
  () => import("@features/cashier-order/CashierOrderRuntimePage"),
);
export const OrderDetailPage = lazy(
  () => import("@features/order-detail/OrderDetailRuntimePage"),
);
export const ComplaintsPage = lazy(
  () => import("@features/complaints/ComplaintsRuntimePage"),
);
export const ComplaintDetailPage = lazy(
  () => import("@features/complaints/ComplaintDetailRuntimePage"),
);
export const PublicContentPage = lazy(
  () => import("@features/content/ContentRuntimePage"),
);
export const BrandsManagementPage = lazy(
  () => import("@features/brands-management/BrandsManagementRuntimePage"),
);
export const LegalEntitiesManagementPage = lazy(
  () =>
    import("@features/legal-entities-management/LegalEntitiesManagementRuntimePage"),
);
export const OutletsManagementPage = lazy(
  () => import("@features/outlets-management/OutletsManagementRuntimePage"),
);
export const KitchensManagementPage = lazy(
  () => import("@features/kitchens-management/KitchensManagementRuntimePage"),
);
export const KitchenEditPage = lazy(
  () => import("@features/kitchens-management/KitchenEditRuntimePage"),
);
export const InventoryPage = lazy(
  () => import("@features/inventory/InventoryRuntimePage"),
);
export const PurchasingPage = lazy(
  () => import("@features/purchasing/PurchasingRuntimePage"),
);
export const WastePage = lazy(() => import("@features/waste/WasteRuntimePage"));
export const AttendancePage = lazy(
  () => import("@features/attendance/AttendanceUnderDevelopmentPage"),
);
export const AccountingPage = lazy(
  () => import("@features/accounting/AccountingRuntimePage"),
);
export const NotificationsPage = lazy(
  () => import("@features/notifications/NotificationsRuntimePage"),
);
export const IntegrationsPage = lazy(
  () => import("@features/integrations/IntegrationsRuntimePage"),
);
export const UsersPage = lazy(() => import("@features/users/UsersRuntimePage"));
export const RolesPage = lazy(() => import("@features/roles/RolesRuntimePage"));
export const ScopesPage = lazy(
  () => import("@features/scopes/ScopesRuntimePage"),
);
export const HiringPostEditorPage = lazy(
  () => import("@features/hiring-post-editor/HiringPostEditorRuntimePage"),
);
export const HiringPostListPage = lazy(
  () => import("@features/hiring-post-editor/HiringPostListRuntimePage"),
);
export const ApplicationsListPage = lazy(
  () => import("@features/applications-list/ApplicationsListRuntimePage"),
);
export const ApplicationDetailPage = lazy(
  () => import("@features/application-detail/ApplicationDetailRuntimePage"),
);
export const EmployeeListPage = lazy(
  () => import("@features/employee-list/EmployeeListRuntimePage"),
);
export const EmployeeDetailPage = lazy(
  () => import("@features/employee-detail/EmployeeDetailRuntimePage"),
);
export const EmployeeFormPage = lazy(
  () => import("@features/employee-form/EmployeeFormRuntimePage"),
);
export const PayrollPage = lazy(
  () => import("@features/payroll/PayrollUnderDevelopmentPage"),
);
export const PlatformOrdersPage = lazy(
  () => import("@features/platform-orders/PlatformOrdersRuntimePage"),
);
export const HrRequestsPage = lazy(
  () => import("@features/hr-requests/HrRequestsRuntimePage"),
);
export const AuditEventsPage = lazy(
  () => import("@features/audit-events/AuditEventsRuntimePage"),
);
export const SecurityEventsPage = lazy(
  () => import("@features/security-events/SecurityEventsRuntimePage"),
);
export const SettingsPage = lazy(
  () => import("@features/settings/SettingsRuntimePage"),
);
export const TaxSimulatorPage = lazy(
  () => import("@features/tax-simulator/TaxSimulatorRuntimePage"),
);
export const HireWorkflowPage = lazy(
  () => import("@features/hire-workflow/HireWorkflowRuntimePage"),
);
export const TerminationWorkflowPage = lazy(
  () => import("@features/termination-workflow/TerminationWorkflowRuntimePage"),
);
export const OpsModuleRuntimePage = lazy(
  () => import("@features/ops-module/OpsModuleRuntimePage"),
);
export const DeliveryBoardPage = lazy(
  () => import("@features/delivery-board/DeliveryBoardRuntimePage"),
);
export const AuthPolicyPage = lazy(
  () => import("@features/settings/AuthPolicyRuntimePage"),
);
export const ReportsPage = lazy(
  () => import("@features/reports/ReportsRuntimePage"),
);
