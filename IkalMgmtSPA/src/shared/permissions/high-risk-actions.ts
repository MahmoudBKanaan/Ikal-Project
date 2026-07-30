export const highRiskActions = Object.freeze({
  ROLE_CHANGE: "security.role.manage",
  SCOPE_CHANGE: "security.scope.manage",
  USER_DISABLE: "security.user.manage",
  CONTENT_PUBLISH: "content.publish",
  PRICE_CHANGE: "menu.price.manage",
  ORDER_CANCELLATION: "orders.order.cancel",
  HR_ACTION: "hr.employee.manage",
  DATA_EXPORT: "data.export",
} as const);
export type HighRiskAction = keyof typeof highRiskActions;
