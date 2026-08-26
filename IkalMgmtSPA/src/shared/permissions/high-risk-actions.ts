import { Permission } from "./permission-catalogue";
import { Scope } from "@shared/scope/scope-catalogue";

export const highRiskActions = Object.freeze({
  ROLE_CHANGE: Permission.SecurityRoleManage,
  SCOPE_CHANGE: Permission.SecurityScopeManage,
  USER_DISABLE: Permission.SecurityUserManage,
  CONTENT_PUBLISH: Permission.ContentPublish,
  PRICE_CHANGE: Permission.MenuPriceManage,
  ORDER_CANCELLATION: Permission.OrdersOrderCancel,
  HR_ACTION: Permission.HrEmployeeManage,
  DATA_EXPORT: Permission.AnalyticsExport,
} as const);
export type HighRiskAction = keyof typeof highRiskActions;

/** Exact scope contract for privileged actions; no parent-scope inheritance. */
export const highRiskActionAccess = Object.freeze({
  ROLE_CHANGE: action(Permission.SecurityRoleManage, [Scope.IkalCompany]),
  SCOPE_CHANGE: action(Permission.SecurityScopeManage, [Scope.IkalCompany]),
  USER_DISABLE: action(Permission.SecurityUserManage, [Scope.IkalCompany]),
  CONTENT_PUBLISH: action(Permission.ContentPublish, [
    Scope.IkalCompany,
    Scope.LegalEntity,
    Scope.Brand,
  ]),
  PRICE_CHANGE: action(Permission.MenuPriceManage, [
    Scope.IkalCompany,
    Scope.LegalEntity,
    Scope.Brand,
    Scope.Outlet,
    Scope.SalesChannel,
  ]),
  ORDER_CANCELLATION: action(Permission.OrdersOrderCancel, [
    Scope.IkalCompany,
    Scope.LegalEntity,
    Scope.Brand,
    Scope.Outlet,
    Scope.Kitchen,
    Scope.SalesChannel,
  ]),
  HR_ACTION: action(Permission.HrEmployeeManage, [
    Scope.IkalCompany,
    Scope.LegalEntity,
    Scope.Outlet,
    Scope.Department,
  ]),
  DATA_EXPORT: action(Permission.AnalyticsExport, [
    Scope.IkalCompany,
    Scope.LegalEntity,
    Scope.Brand,
    Scope.Outlet,
    Scope.Kitchen,
    Scope.Department,
    Scope.SalesChannel,
  ]),
} as const);

function action(
  permission: (typeof highRiskActions)[HighRiskAction],
  scopes: readonly (typeof Scope)[keyof typeof Scope][],
) {
  return Object.freeze({ permission, scopes: Object.freeze(scopes) });
}
