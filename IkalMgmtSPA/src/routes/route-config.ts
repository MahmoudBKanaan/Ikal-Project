import { matchPath } from "react-router-dom";

import {
  routeRegistry,
  type AppRoute,
  type RouteMetadata,
} from "./route-registry";

export type { AppRoute, RouteMetadata } from "./route-registry";

export const routeDefinitions = Object.freeze(
  routeRegistry.map((route) =>
    Object.freeze({
      id: route.id,
      path: route.path,
      public: route.authentication === "anonymous",
      navigation:
        route.authentication === "anonymous"
          ? ("auth-entry" as const)
          : ("application-entry" as const),
      lazy: true as const,
    }),
  ),
);

// PostgreSQL and java.util.UUID accept the canonical 8-4-4-4-12 hexadecimal
// representation without requiring RFC version/variant bits. Deterministic
// seed IDs use that valid representation, so route validation must match the
// backend contract rather than reject those resources before an API request.
const uuid = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/iu;
const uuidOrNew =
  /^(?:new|[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12})$/iu;
const parameterRules: Partial<
  Record<AppRoute, Readonly<Record<string, RegExp>>>
> = {
  "kitchen-editor": {
    kitchenId: uuid,
  },
  "menu-detail": { menuId: uuid },
  "item-editor": { itemId: uuid },
  "price-editor": { itemId: uuid },
  "offer-campaign-detail": { campaignId: uuid },
  "customer-detail": { customerId: uuid },
  "blacklist-detail": { caseId: uuid },
  "blacklist-editor": { caseId: uuid },
  "order-detail": { orderId: uuid },
  "delivery-detail": { deliveryId: uuid },
  "complaint-detail": { complaintId: uuid },
  "content-page-detail": { pageId: uuid },
  "content-page-editor": { pageId: uuid },
  "roles-detail": { roleId: uuid },
  "roles-editor": { roleId: uuid },
  "content-contact-message-detail": { messageId: uuid },
  "application-detail": { applicationId: uuid },
  "employee-detail": { employeeId: uuid },
  "salary-profile": { employeeId: uuid },
  "payroll-run-detail": { runId: uuid },
  "platform-order-detail": { platformOrderId: uuid },
  "platform-order-map": { platformOrderId: uuid },
  "platform-order-reprocess": { platformOrderId: uuid },
  "termination-detail": { terminationId: uuid },
  "hr-request-detail": { requestId: uuid },
  "onboarding-detail": { onboardingId: uuid },
  "purchase-order-detail": { purchaseOrderId: uuid },
  "purchase-order-editor": { purchaseOrderId: uuid },
  "goods-receipt-create": { purchaseOrderId: uuid },
  "goods-receipt-detail": { receiptId: uuid },
  "waste-detail": { wasteEventId: uuid },
  "waste-editor": { wasteEventId: uuid },
  "attendance-record-detail": { attendanceRecordId: uuid },
  "attendance-shift-editor": { attendanceShiftId: uuid },
  "attendance-correction-detail": { attendanceCorrectionId: uuid },
  "accounting-journal-detail": { journalId: uuid },
  "tax-submission-detail": { submissionId: uuid },
  "notification-template-detail": { templateId: uuid },
  "notification-template-editor": { templateId: uuid },
  "notification-template-preview": { templateId: uuid },
  "integration-account-editor": { accountId: uuid },
  "integration-outbox-detail": { outboxId: uuid },
  "integration-inbox-detail": { inboxId: uuid },
  "employee-form": {
    employeeId: uuidOrNew,
  },
  "hiring-post-editor": {
    jobId: uuidOrNew,
  },
};

export function matchRoute(pathname: string): RouteMetadata | null {
  for (const route of routeRegistry) {
    const match = matchPath({ path: route.path, end: true }, pathname);
    if (match === null) continue;
    const rules = parameterRules[route.id];
    if (
      rules !== undefined &&
      Object.entries(rules).some(
        ([name, pattern]) => !pattern.test(match.params[name] ?? ""),
      )
    ) {
      continue;
    }
    return route;
  }
  return null;
}

export function resolveRoute(pathname: string): AppRoute {
  return matchRoute(pathname)?.id ?? "not-found";
}

function routeParameter(
  pathname: string,
  routeId: AppRoute,
  name: string,
): string | null {
  const route = routeRegistry.find(({ id }) => id === routeId);
  if (route === undefined) return null;
  if (matchRoute(pathname)?.id !== routeId) return null;
  return (
    matchPath({ path: route.path, end: true }, pathname)?.params[name] ?? null
  );
}

export const employeeIdFromPath = (path: string) =>
  routeParameter(path, "employee-detail", "employeeId");
export const employeeEditIdFromPath = (path: string) =>
  routeParameter(path, "employee-form", "employeeId");
export const salaryEmployeeIdFromPath = (path: string) =>
  routeParameter(path, "salary-profile", "employeeId");
export const payrollRunIdFromPath = (path: string) =>
  routeParameter(path, "payroll-run-detail", "runId");
export const platformOrderIdFromPath = (path: string) =>
  routeParameter(path, "platform-order-detail", "platformOrderId") ??
  routeParameter(path, "platform-order-map", "platformOrderId") ??
  routeParameter(path, "platform-order-reprocess", "platformOrderId");
export const terminationIdFromPath = (path: string) =>
  routeParameter(path, "termination-detail", "terminationId");
export const hrRequestIdFromPath = (path: string) =>
  routeParameter(path, "hr-request-detail", "requestId");
export const onboardingIdFromPath = (path: string) =>
  routeParameter(path, "onboarding-detail", "onboardingId");
export const purchaseOrderIdFromPath = (path: string) =>
  routeParameter(path, "purchase-order-detail", "purchaseOrderId") ??
  routeParameter(path, "purchase-order-editor", "purchaseOrderId") ??
  routeParameter(path, "goods-receipt-create", "purchaseOrderId");
export const goodsReceiptIdFromPath = (path: string) =>
  routeParameter(path, "goods-receipt-detail", "receiptId");
export const wasteEventIdFromPath = (path: string) =>
  routeParameter(path, "waste-detail", "wasteEventId") ??
  routeParameter(path, "waste-editor", "wasteEventId");
export const attendanceRecordIdFromPath = (path: string) =>
  routeParameter(path, "attendance-record-detail", "attendanceRecordId");
export const attendanceShiftIdFromPath = (path: string) =>
  routeParameter(path, "attendance-shift-editor", "attendanceShiftId");
export const attendanceCorrectionIdFromPath = (path: string) =>
  routeParameter(
    path,
    "attendance-correction-detail",
    "attendanceCorrectionId",
  );
export const accountingJournalIdFromPath = (path: string) =>
  routeParameter(path, "accounting-journal-detail", "journalId");
export const taxSubmissionIdFromPath = (path: string) =>
  routeParameter(path, "tax-submission-detail", "submissionId");
export const notificationTemplateIdFromPath = (path: string) =>
  routeParameter(path, "notification-template-detail", "templateId") ??
  routeParameter(path, "notification-template-editor", "templateId") ??
  routeParameter(path, "notification-template-preview", "templateId");
export const integrationResourceIdFromPath = (path: string) =>
  routeParameter(path, "integration-account-editor", "accountId") ??
  routeParameter(path, "integration-outbox-detail", "outboxId") ??
  routeParameter(path, "integration-inbox-detail", "inboxId");
export const jobIdFromPath = (path: string) =>
  routeParameter(path, "hiring-post-editor", "jobId");
export const applicationIdFromPath = (path: string) =>
  routeParameter(path, "application-detail", "applicationId");
export const customerIdFromPath = (path: string) =>
  routeParameter(path, "customer-detail", "customerId");
export const caseIdFromPath = (path: string) =>
  routeParameter(path, "blacklist-detail", "caseId") ??
  routeParameter(path, "blacklist-editor", "caseId");
export const orderIdFromPath = (path: string) =>
  routeParameter(path, "order-detail", "orderId");
export const deliveryIdFromPath = (path: string) =>
  routeParameter(path, "delivery-detail", "deliveryId");
export const complaintIdFromPath = (path: string) =>
  routeParameter(path, "complaint-detail", "complaintId");
export const contentPageIdFromPath = (path: string) =>
  routeParameter(path, "content-page-detail", "pageId") ??
  routeParameter(path, "content-page-editor", "pageId");
export const contactMessageIdFromPath = (path: string) =>
  routeParameter(path, "content-contact-message-detail", "messageId");
export const roleIdFromPath = (path: string) =>
  routeParameter(path, "roles-detail", "roleId") ??
  routeParameter(path, "roles-editor", "roleId");
export const menuIdFromPath = (path: string) =>
  routeParameter(path, "menu-detail", "menuId");
export const itemIdFromPath = (path: string) =>
  (matchRoute(path)?.id === "item-editor-create" ? "new" : null) ??
  routeParameter(path, "item-editor", "itemId") ??
  routeParameter(path, "price-editor", "itemId");
export const offerCampaignIdFromPath = (path: string) =>
  routeParameter(path, "offer-campaign-detail", "campaignId");
export const kitchenIdFromPath = (path: string) =>
  routeParameter(path, "kitchen-editor", "kitchenId");

export function isPublicRoute(route: AppRoute): boolean {
  return routeRegistry.some(
    ({ id, authentication }) => id === route && authentication === "anonymous",
  );
}
