/**
 * @generated from ../contracts/openapi/ikal-api.yaml
 * Do not edit. Run `pnpm api:generate`.
 */
export const generatedOperations = [
  {
    "operationId": "searchChartOfAccounts",
    "method": "GET",
    "path": "/api/v1/accounting/accounts"
  },
  {
    "operationId": "createChartOfAccount",
    "method": "POST",
    "path": "/api/v1/accounting/accounts"
  },
  {
    "operationId": "getChartOfAccount",
    "method": "GET",
    "path": "/api/v1/accounting/accounts/{id}"
  },
  {
    "operationId": "updateChartOfAccount",
    "method": "PATCH",
    "path": "/api/v1/accounting/accounts/{id}"
  },
  {
    "operationId": "accountingInvoices",
    "method": "GET",
    "path": "/api/v1/accounting/invoices"
  },
  {
    "operationId": "searchJournalEntries",
    "method": "GET",
    "path": "/api/v1/accounting/journals"
  },
  {
    "operationId": "createJournalEntry",
    "method": "POST",
    "path": "/api/v1/accounting/journals"
  },
  {
    "operationId": "getJournalEntry",
    "method": "GET",
    "path": "/api/v1/accounting/journals/{id}"
  },
  {
    "operationId": "postJournalEntry",
    "method": "POST",
    "path": "/api/v1/accounting/journals/{id}/post"
  },
  {
    "operationId": "reverseJournalEntry",
    "method": "POST",
    "path": "/api/v1/accounting/journals/{id}/reverse"
  },
  {
    "operationId": "getGeneralLedger",
    "method": "GET",
    "path": "/api/v1/accounting/ledger"
  },
  {
    "operationId": "searchAccountingPeriods",
    "method": "GET",
    "path": "/api/v1/accounting/periods"
  },
  {
    "operationId": "createAccountingPeriod",
    "method": "POST",
    "path": "/api/v1/accounting/periods"
  },
  {
    "operationId": "getAccountingPeriod",
    "method": "GET",
    "path": "/api/v1/accounting/periods/{id}"
  },
  {
    "operationId": "closeAccountingPeriod",
    "method": "POST",
    "path": "/api/v1/accounting/periods/{id}/close"
  },
  {
    "operationId": "reopenAccountingPeriod",
    "method": "POST",
    "path": "/api/v1/accounting/periods/{id}/reopen"
  },
  {
    "operationId": "reconcileAccountingSourcePostings",
    "method": "GET",
    "path": "/api/v1/accounting/source-postings/reconciliation"
  },
  {
    "operationId": "searchAttendanceCorrections",
    "method": "GET",
    "path": "/api/v1/attendance/corrections"
  },
  {
    "operationId": "requestAttendanceCorrection",
    "method": "POST",
    "path": "/api/v1/attendance/corrections"
  },
  {
    "operationId": "getAttendanceCorrection",
    "method": "GET",
    "path": "/api/v1/attendance/corrections/{id}"
  },
  {
    "operationId": "approveAttendanceCorrection",
    "method": "POST",
    "path": "/api/v1/attendance/corrections/{id}/approve"
  },
  {
    "operationId": "rejectAttendanceCorrection",
    "method": "POST",
    "path": "/api/v1/attendance/corrections/{id}/reject"
  },
  {
    "operationId": "searchAttendanceEmployees",
    "method": "GET",
    "path": "/api/v1/attendance/employees"
  },
  {
    "operationId": "searchAttendanceRecords",
    "method": "GET",
    "path": "/api/v1/attendance/records"
  },
  {
    "operationId": "getAttendanceRecord",
    "method": "GET",
    "path": "/api/v1/attendance/records/{id}"
  },
  {
    "operationId": "checkOutAttendance",
    "method": "POST",
    "path": "/api/v1/attendance/records/{id}/check-out"
  },
  {
    "operationId": "checkInAttendance",
    "method": "POST",
    "path": "/api/v1/attendance/records/check-in"
  },
  {
    "operationId": "searchAttendanceShifts",
    "method": "GET",
    "path": "/api/v1/attendance/shifts"
  },
  {
    "operationId": "createAttendanceShift",
    "method": "POST",
    "path": "/api/v1/attendance/shifts"
  },
  {
    "operationId": "getAttendanceShift",
    "method": "GET",
    "path": "/api/v1/attendance/shifts/{id}"
  },
  {
    "operationId": "updateAttendanceShift",
    "method": "PATCH",
    "path": "/api/v1/attendance/shifts/{id}"
  },
  {
    "operationId": "searchAuditEvents",
    "method": "GET",
    "path": "/api/v1/audit/events"
  },
  {
    "operationId": "getAuditEvent",
    "method": "GET",
    "path": "/api/v1/audit/events/{id}"
  },
  {
    "operationId": "exportAuditEvents",
    "method": "POST",
    "path": "/api/v1/audit/events/exports"
  },
  {
    "operationId": "listSecurityEvents",
    "method": "GET",
    "path": "/api/v1/audit/security-events"
  },
  {
    "operationId": "getSecurityEvent",
    "method": "GET",
    "path": "/api/v1/audit/security-events/{id}"
  },
  {
    "operationId": "resolveSecurityEvent",
    "method": "POST",
    "path": "/api/v1/audit/security-events/{id}/resolve"
  },
  {
    "operationId": "listUnresolvedSecurityAlerts",
    "method": "GET",
    "path": "/api/v1/audit/security-events/alerts"
  },
  {
    "operationId": "searchSecurityEvents",
    "method": "POST",
    "path": "/api/v1/audit/security-events/search"
  },
  {
    "operationId": "disable_1",
    "method": "DELETE",
    "path": "/api/v1/auth/biometric"
  },
  {
    "operationId": "status",
    "method": "GET",
    "path": "/api/v1/auth/biometric"
  },
  {
    "operationId": "challenge",
    "method": "POST",
    "path": "/api/v1/auth/biometric/challenge"
  },
  {
    "operationId": "enroll",
    "method": "POST",
    "path": "/api/v1/auth/biometric/enroll"
  },
  {
    "operationId": "login_1",
    "method": "POST",
    "path": "/api/v1/auth/biometric/login"
  },
  {
    "operationId": "customerLogin",
    "method": "POST",
    "path": "/api/v1/auth/customer/login"
  },
  {
    "operationId": "login",
    "method": "POST",
    "path": "/api/v1/auth/login"
  },
  {
    "operationId": "logout_1",
    "method": "POST",
    "path": "/api/v1/auth/logout"
  },
  {
    "operationId": "attachApple",
    "method": "POST",
    "path": "/api/v1/auth/oauth/apple"
  },
  {
    "operationId": "attachGoogle",
    "method": "POST",
    "path": "/api/v1/auth/oauth/google"
  },
  {
    "operationId": "confirm",
    "method": "POST",
    "path": "/api/v1/auth/password-reset/confirm"
  },
  {
    "operationId": "request",
    "method": "POST",
    "path": "/api/v1/auth/password-reset/request"
  },
  {
    "operationId": "refresh",
    "method": "POST",
    "path": "/api/v1/auth/refresh"
  },
  {
    "operationId": "register_1",
    "method": "POST",
    "path": "/api/v1/auth/register"
  },
  {
    "operationId": "current",
    "method": "GET",
    "path": "/api/v1/auth/session"
  },
  {
    "operationId": "logout",
    "method": "POST",
    "path": "/api/v1/auth/session/logout"
  },
  {
    "operationId": "revokeAll",
    "method": "POST",
    "path": "/api/v1/auth/session/revoke-all"
  },
  {
    "operationId": "blacklistCases",
    "method": "GET",
    "path": "/api/v1/blacklist-cases"
  },
  {
    "operationId": "createBlacklist",
    "method": "POST",
    "path": "/api/v1/blacklist-cases"
  },
  {
    "operationId": "blacklistCase",
    "method": "GET",
    "path": "/api/v1/blacklist-cases/{id}"
  },
  {
    "operationId": "updateBlacklist",
    "method": "PATCH",
    "path": "/api/v1/blacklist-cases/{id}"
  },
  {
    "operationId": "activateBlacklist",
    "method": "POST",
    "path": "/api/v1/blacklist-cases/{id}/activate"
  },
  {
    "operationId": "expireBlacklist",
    "method": "POST",
    "path": "/api/v1/blacklist-cases/{id}/expire"
  },
  {
    "operationId": "restoreBlacklist",
    "method": "POST",
    "path": "/api/v1/blacklist-cases/{id}/restore"
  },
  {
    "operationId": "searchBrands",
    "method": "GET",
    "path": "/api/v1/brands"
  },
  {
    "operationId": "createBrand",
    "method": "POST",
    "path": "/api/v1/brands"
  },
  {
    "operationId": "get",
    "method": "GET",
    "path": "/api/v1/brands/{brandId}/contact"
  },
  {
    "operationId": "upsert",
    "method": "PUT",
    "path": "/api/v1/brands/{brandId}/contact"
  },
  {
    "operationId": "getBrand",
    "method": "GET",
    "path": "/api/v1/brands/{id}"
  },
  {
    "operationId": "updateBrand",
    "method": "PATCH",
    "path": "/api/v1/brands/{id}"
  },
  {
    "operationId": "activateBrand",
    "method": "POST",
    "path": "/api/v1/brands/{id}/activate"
  },
  {
    "operationId": "deactivateBrand",
    "method": "POST",
    "path": "/api/v1/brands/{id}/deactivate"
  },
  {
    "operationId": "listDestinations",
    "method": "GET",
    "path": "/api/v1/brands/{id}/destinations"
  },
  {
    "operationId": "createDestination",
    "method": "POST",
    "path": "/api/v1/brands/{id}/destinations"
  },
  {
    "operationId": "deleteDestination",
    "method": "DELETE",
    "path": "/api/v1/brands/{id}/destinations/{destinationId}"
  },
  {
    "operationId": "updateDestination",
    "method": "PATCH",
    "path": "/api/v1/brands/{id}/destinations/{destinationId}"
  },
  {
    "operationId": "search",
    "method": "GET",
    "path": "/api/v1/complaints"
  },
  {
    "operationId": "createDownloadUrl",
    "method": "GET",
    "path": "/api/v1/complaints/{complaintId}/attachments/{attachmentId}/download-url"
  },
  {
    "operationId": "get_6",
    "method": "GET",
    "path": "/api/v1/complaints/{id}"
  },
  {
    "operationId": "assign",
    "method": "POST",
    "path": "/api/v1/complaints/{id}/assign"
  },
  {
    "operationId": "close",
    "method": "POST",
    "path": "/api/v1/complaints/{id}/close"
  },
  {
    "operationId": "reject",
    "method": "POST",
    "path": "/api/v1/complaints/{id}/reject"
  },
  {
    "operationId": "reopen",
    "method": "POST",
    "path": "/api/v1/complaints/{id}/reopen"
  },
  {
    "operationId": "reply",
    "method": "POST",
    "path": "/api/v1/complaints/{id}/reply"
  },
  {
    "operationId": "resolve",
    "method": "POST",
    "path": "/api/v1/complaints/{id}/resolve"
  },
  {
    "operationId": "unassign",
    "method": "POST",
    "path": "/api/v1/complaints/{id}/unassign"
  },
  {
    "operationId": "listBanners",
    "method": "GET",
    "path": "/api/v1/content/banners"
  },
  {
    "operationId": "createBanner",
    "method": "POST",
    "path": "/api/v1/content/banners"
  },
  {
    "operationId": "updateBanner",
    "method": "PATCH",
    "path": "/api/v1/content/banners/{id}"
  },
  {
    "operationId": "updateContentBlock",
    "method": "PATCH",
    "path": "/api/v1/content/blocks/{id}"
  },
  {
    "operationId": "searchContactMessages",
    "method": "GET",
    "path": "/api/v1/content/contact-messages"
  },
  {
    "operationId": "getContactMessage",
    "method": "GET",
    "path": "/api/v1/content/contact-messages/{id}"
  },
  {
    "operationId": "resolveContactMessage",
    "method": "POST",
    "path": "/api/v1/content/contact-messages/{id}/resolve"
  },
  {
    "operationId": "listFaqs",
    "method": "GET",
    "path": "/api/v1/content/faqs"
  },
  {
    "operationId": "createFaq",
    "method": "POST",
    "path": "/api/v1/content/faqs"
  },
  {
    "operationId": "updateFaq",
    "method": "PATCH",
    "path": "/api/v1/content/faqs/{id}"
  },
  {
    "operationId": "publishFaq",
    "method": "POST",
    "path": "/api/v1/content/faqs/{id}/publish"
  },
  {
    "operationId": "list_3",
    "method": "GET",
    "path": "/api/v1/content/hero-images"
  },
  {
    "operationId": "create_5",
    "method": "POST",
    "path": "/api/v1/content/hero-images"
  },
  {
    "operationId": "remove",
    "method": "DELETE",
    "path": "/api/v1/content/hero-images/{id}"
  },
  {
    "operationId": "reorder",
    "method": "PUT",
    "path": "/api/v1/content/hero-images/order"
  },
  {
    "operationId": "listLegalDocuments",
    "method": "GET",
    "path": "/api/v1/content/legal-documents"
  },
  {
    "operationId": "createLegalDocument",
    "method": "POST",
    "path": "/api/v1/content/legal-documents"
  },
  {
    "operationId": "updateLegalDocument",
    "method": "PATCH",
    "path": "/api/v1/content/legal-documents/{id}"
  },
  {
    "operationId": "publishLegalDocument",
    "method": "POST",
    "path": "/api/v1/content/legal-documents/{id}/publish"
  },
  {
    "operationId": "listContentPages",
    "method": "GET",
    "path": "/api/v1/content/pages"
  },
  {
    "operationId": "createContentPage",
    "method": "POST",
    "path": "/api/v1/content/pages"
  },
  {
    "operationId": "getContentPage",
    "method": "GET",
    "path": "/api/v1/content/pages/{id}"
  },
  {
    "operationId": "updateContentPage",
    "method": "PATCH",
    "path": "/api/v1/content/pages/{id}"
  },
  {
    "operationId": "listBlocks",
    "method": "GET",
    "path": "/api/v1/content/pages/{id}/blocks"
  },
  {
    "operationId": "createContentBlock",
    "method": "POST",
    "path": "/api/v1/content/pages/{id}/blocks"
  },
  {
    "operationId": "reorderContentBlocks",
    "method": "POST",
    "path": "/api/v1/content/pages/{id}/blocks/reorder"
  },
  {
    "operationId": "previewContentPage",
    "method": "POST",
    "path": "/api/v1/content/pages/{id}/preview"
  },
  {
    "operationId": "publishContentPage",
    "method": "POST",
    "path": "/api/v1/content/pages/{id}/publish"
  },
  {
    "operationId": "unpublishContentPage",
    "method": "POST",
    "path": "/api/v1/content/pages/{id}/unpublish"
  },
  {
    "operationId": "searchPromotionCoupons",
    "method": "GET",
    "path": "/api/v1/coupons"
  },
  {
    "operationId": "createPromotionCoupon",
    "method": "POST",
    "path": "/api/v1/coupons"
  },
  {
    "operationId": "deactivatePromotionCoupon",
    "method": "POST",
    "path": "/api/v1/coupons/{id}/deactivate"
  },
  {
    "operationId": "createPromotionCouponBatch",
    "method": "POST",
    "path": "/api/v1/coupons/batches"
  },
  {
    "operationId": "searchPromotionCouponRedemptions",
    "method": "GET",
    "path": "/api/v1/coupons/redemptions"
  },
  {
    "operationId": "list_2",
    "method": "GET",
    "path": "/api/v1/customer/addresses"
  },
  {
    "operationId": "create_4",
    "method": "POST",
    "path": "/api/v1/customer/addresses"
  },
  {
    "operationId": "delete",
    "method": "DELETE",
    "path": "/api/v1/customer/addresses/{id}"
  },
  {
    "operationId": "update",
    "method": "PATCH",
    "path": "/api/v1/customer/addresses/{id}"
  },
  {
    "operationId": "makeDefault_1",
    "method": "POST",
    "path": "/api/v1/customer/addresses/{id}/default"
  },
  {
    "operationId": "list_1",
    "method": "GET",
    "path": "/api/v1/customer/complaints"
  },
  {
    "operationId": "create_3",
    "method": "POST",
    "path": "/api/v1/customer/complaints"
  },
  {
    "operationId": "attach",
    "method": "POST",
    "path": "/api/v1/customer/complaints/{complaintId}/attachments"
  },
  {
    "operationId": "get_5",
    "method": "GET",
    "path": "/api/v1/customer/complaints/{id}"
  },
  {
    "operationId": "messages",
    "method": "GET",
    "path": "/api/v1/customer/complaints/{id}/messages"
  },
  {
    "operationId": "requestUpload",
    "method": "POST",
    "path": "/api/v1/customer/complaints/attachments/upload-request"
  },
  {
    "operationId": "completeUpload",
    "method": "POST",
    "path": "/api/v1/customer/complaints/attachments/upload-request/{id}/complete"
  },
  {
    "operationId": "get_4",
    "method": "GET",
    "path": "/api/v1/customer/loyalty"
  },
  {
    "operationId": "list_8",
    "method": "GET",
    "path": "/api/v1/customer/notifications"
  },
  {
    "operationId": "list",
    "method": "GET",
    "path": "/api/v1/customer/orders"
  },
  {
    "operationId": "create_1",
    "method": "POST",
    "path": "/api/v1/customer/orders"
  },
  {
    "operationId": "getOrder_1",
    "method": "GET",
    "path": "/api/v1/customer/orders/{id}"
  },
  {
    "operationId": "requestCancellation",
    "method": "POST",
    "path": "/api/v1/customer/orders/{id}/cancel-request"
  },
  {
    "operationId": "getPayment",
    "method": "GET",
    "path": "/api/v1/customer/orders/{id}/payment"
  },
  {
    "operationId": "create_2",
    "method": "POST",
    "path": "/api/v1/customer/orders/{id}/rating"
  },
  {
    "operationId": "quote_1",
    "method": "POST",
    "path": "/api/v1/customer/orders/{id}/reorder-quote"
  },
  {
    "operationId": "getCustomerOrderTracking",
    "method": "GET",
    "path": "/api/v1/customer/orders/{id}/tracking"
  },
  {
    "operationId": "get_1",
    "method": "GET",
    "path": "/api/v1/customer/orders/{orderId}/receipt"
  },
  {
    "operationId": "ensure",
    "method": "POST",
    "path": "/api/v1/customer/orders/{orderId}/receipt"
  },
  {
    "operationId": "pdf",
    "method": "GET",
    "path": "/api/v1/customer/orders/{orderId}/receipt/pdf"
  },
  {
    "operationId": "xml",
    "method": "GET",
    "path": "/api/v1/customer/orders/{orderId}/receipt/xml"
  },
  {
    "operationId": "list_7",
    "method": "GET",
    "path": "/api/v1/customer/payment-methods"
  },
  {
    "operationId": "delete_1",
    "method": "DELETE",
    "path": "/api/v1/customer/payment-methods/{id}"
  },
  {
    "operationId": "makeDefault",
    "method": "PUT",
    "path": "/api/v1/customer/payment-methods/{id}/default"
  },
  {
    "operationId": "preferences",
    "method": "GET",
    "path": "/api/v1/customer/preferences"
  },
  {
    "operationId": "updatePreferences",
    "method": "PUT",
    "path": "/api/v1/customer/preferences"
  },
  {
    "operationId": "listOwnPrivacyRequests",
    "method": "GET",
    "path": "/api/v1/customer/privacy-requests"
  },
  {
    "operationId": "createCustomerPrivacyRequest",
    "method": "POST",
    "path": "/api/v1/customer/privacy-requests"
  },
  {
    "operationId": "getProfile",
    "method": "GET",
    "path": "/api/v1/customer/profile"
  },
  {
    "operationId": "updateProfile",
    "method": "PATCH",
    "path": "/api/v1/customer/profile"
  },
  {
    "operationId": "createProfileImageUploadRequest",
    "method": "POST",
    "path": "/api/v1/customer/profile/image/upload-request"
  },
  {
    "operationId": "completeProfileImageUpload",
    "method": "POST",
    "path": "/api/v1/customer/profile/image/upload-request/{id}/complete"
  },
  {
    "operationId": "register",
    "method": "POST",
    "path": "/api/v1/customer/push-devices"
  },
  {
    "operationId": "unregister",
    "method": "DELETE",
    "path": "/api/v1/customer/push-devices/{deviceId}"
  },
  {
    "operationId": "quote",
    "method": "POST",
    "path": "/api/v1/customer/quotes"
  },
  {
    "operationId": "eligibility",
    "method": "GET",
    "path": "/api/v1/customer/rating-eligibility"
  },
  {
    "operationId": "reportRating",
    "method": "POST",
    "path": "/api/v1/customer/ratings/{id}/reports"
  },
  {
    "operationId": "searchCustomers",
    "method": "GET",
    "path": "/api/v1/customers"
  },
  {
    "operationId": "getCustomer",
    "method": "GET",
    "path": "/api/v1/customers/{id}"
  },
  {
    "operationId": "list_6",
    "method": "GET",
    "path": "/api/v1/customers/{id}/addresses"
  },
  {
    "operationId": "assessCustomerAddressServiceability",
    "method": "GET",
    "path": "/api/v1/customers/{id}/addresses/{addressId}/serviceability"
  },
  {
    "operationId": "customerComplaints",
    "method": "GET",
    "path": "/api/v1/customers/{id}/complaints"
  },
  {
    "operationId": "customerConsents",
    "method": "GET",
    "path": "/api/v1/customers/{id}/consents"
  },
  {
    "operationId": "customerOrders",
    "method": "GET",
    "path": "/api/v1/customers/{id}/orders"
  },
  {
    "operationId": "privacyRequests",
    "method": "GET",
    "path": "/api/v1/customers/{id}/privacy-requests"
  },
  {
    "operationId": "getPrivacyRequest",
    "method": "GET",
    "path": "/api/v1/customers/{id}/privacy-requests/{requestId}"
  },
  {
    "operationId": "resolvePrivacyRequest",
    "method": "POST",
    "path": "/api/v1/customers/{id}/privacy-requests/{requestId}/resolve"
  },
  {
    "operationId": "customerRatings",
    "method": "GET",
    "path": "/api/v1/customers/{id}/ratings"
  },
  {
    "operationId": "createCustomerExport",
    "method": "POST",
    "path": "/api/v1/customers/exports"
  },
  {
    "operationId": "getCustomerExport",
    "method": "GET",
    "path": "/api/v1/customers/exports/{id}"
  },
  {
    "operationId": "downloadCustomerExport",
    "method": "POST",
    "path": "/api/v1/customers/exports/{id}/download"
  },
  {
    "operationId": "getManagementDashboard",
    "method": "GET",
    "path": "/api/v1/dashboard"
  },
  {
    "operationId": "searchDeliveries",
    "method": "GET",
    "path": "/api/v1/deliveries"
  },
  {
    "operationId": "getDelivery",
    "method": "GET",
    "path": "/api/v1/deliveries/{id}"
  },
  {
    "operationId": "assignDeliveryCourier",
    "method": "POST",
    "path": "/api/v1/deliveries/{id}/assign"
  },
  {
    "operationId": "markDeliveryDelivered",
    "method": "POST",
    "path": "/api/v1/deliveries/{id}/delivered"
  },
  {
    "operationId": "markDeliveryFailed",
    "method": "POST",
    "path": "/api/v1/deliveries/{id}/failed"
  },
  {
    "operationId": "updateDeliveryLocation",
    "method": "POST",
    "path": "/api/v1/deliveries/{id}/location"
  },
  {
    "operationId": "markDeliveryOutForDelivery",
    "method": "POST",
    "path": "/api/v1/deliveries/{id}/out-for-delivery"
  },
  {
    "operationId": "markDeliveryPickedUp",
    "method": "POST",
    "path": "/api/v1/deliveries/{id}/picked-up"
  },
  {
    "operationId": "getCarrierAssignmentPolicy",
    "method": "GET",
    "path": "/api/v1/delivery/carrier-assignment-policy"
  },
  {
    "operationId": "updateCarrierAssignmentPolicy",
    "method": "PUT",
    "path": "/api/v1/delivery/carrier-assignment-policy"
  },
  {
    "operationId": "searchDeliveryCarriers",
    "method": "GET",
    "path": "/api/v1/delivery/carriers"
  },
  {
    "operationId": "createDeliveryCarrier",
    "method": "POST",
    "path": "/api/v1/delivery/carriers"
  },
  {
    "operationId": "deleteDeliveryCarrier",
    "method": "DELETE",
    "path": "/api/v1/delivery/carriers/{id}"
  },
  {
    "operationId": "updateDeliveryCarrier",
    "method": "PATCH",
    "path": "/api/v1/delivery/carriers/{id}"
  },
  {
    "operationId": "searchDeliveryCouriers",
    "method": "GET",
    "path": "/api/v1/delivery/couriers"
  },
  {
    "operationId": "createDeliveryCourier",
    "method": "POST",
    "path": "/api/v1/delivery/couriers"
  },
  {
    "operationId": "updateDeliveryCourier",
    "method": "PATCH",
    "path": "/api/v1/delivery/couriers/{id}"
  },
  {
    "operationId": "searchDeliveryZones",
    "method": "GET",
    "path": "/api/v1/delivery/zones"
  },
  {
    "operationId": "createDeliveryZone",
    "method": "POST",
    "path": "/api/v1/delivery/zones"
  },
  {
    "operationId": "updateDeliveryZone",
    "method": "PATCH",
    "path": "/api/v1/delivery/zones/{id}"
  },
  {
    "operationId": "setDevFileScanResult",
    "method": "POST",
    "path": "/api/v1/dev/files/{id}/scan-result"
  },
  {
    "operationId": "deliverDevMessage",
    "method": "POST",
    "path": "/api/v1/dev/messages/{id}/deliver"
  },
  {
    "operationId": "failDevMessage",
    "method": "POST",
    "path": "/api/v1/dev/messages/{id}/fail"
  },
  {
    "operationId": "runDevOutbox",
    "method": "POST",
    "path": "/api/v1/dev/outbox/run"
  },
  {
    "operationId": "clearDevProviderFaults",
    "method": "DELETE",
    "path": "/api/v1/dev/provider-faults"
  },
  {
    "operationId": "configureDevProviderFault",
    "method": "POST",
    "path": "/api/v1/dev/provider-faults"
  },
  {
    "operationId": "resetDevEnvironment",
    "method": "POST",
    "path": "/api/v1/dev/reset"
  },
  {
    "operationId": "generateDevSecurityEvent",
    "method": "POST",
    "path": "/api/v1/dev/security-events"
  },
  {
    "operationId": "getDevSeedManifest",
    "method": "GET",
    "path": "/api/v1/dev/seed-manifest"
  },
  {
    "operationId": "advanceDevTime",
    "method": "POST",
    "path": "/api/v1/dev/time/advance"
  },
  {
    "operationId": "injectZatcaSimulatorResult",
    "method": "POST",
    "path": "/api/v1/dev/zatca-simulator/results"
  },
  {
    "operationId": "getFileMetadata",
    "method": "GET",
    "path": "/api/v1/files/{id}"
  },
  {
    "operationId": "deactivateFile",
    "method": "POST",
    "path": "/api/v1/files/{id}/deactivate"
  },
  {
    "operationId": "createFileDownloadUrl",
    "method": "POST",
    "path": "/api/v1/files/{id}/download-url"
  },
  {
    "operationId": "getFileScanStatus",
    "method": "GET",
    "path": "/api/v1/files/{id}/scan-status"
  },
  {
    "operationId": "createFileUploadRequest",
    "method": "POST",
    "path": "/api/v1/files/upload-requests"
  },
  {
    "operationId": "completeFileUploadRequest",
    "method": "POST",
    "path": "/api/v1/files/upload-requests/{id}/complete"
  },
  {
    "operationId": "updateEmployeeAssignment",
    "method": "PATCH",
    "path": "/api/v1/hr/assignments/{id}"
  },
  {
    "operationId": "revokeEmployeeDocument",
    "method": "POST",
    "path": "/api/v1/hr/employee-documents/{id}/revoke"
  },
  {
    "operationId": "searchEmployees",
    "method": "GET",
    "path": "/api/v1/hr/employees"
  },
  {
    "operationId": "createEmployee",
    "method": "POST",
    "path": "/api/v1/hr/employees"
  },
  {
    "operationId": "getEmployeeAttendance",
    "method": "GET",
    "path": "/api/v1/hr/employees/{employeeId}/attendance"
  },
  {
    "operationId": "listEmployeeDocuments",
    "method": "GET",
    "path": "/api/v1/hr/employees/{employeeId}/documents"
  },
  {
    "operationId": "createEmployeeDocument",
    "method": "POST",
    "path": "/api/v1/hr/employees/{employeeId}/documents"
  },
  {
    "operationId": "getEmployeeLifecycle",
    "method": "GET",
    "path": "/api/v1/hr/employees/{employeeId}/lifecycle"
  },
  {
    "operationId": "getEmployee",
    "method": "GET",
    "path": "/api/v1/hr/employees/{id}"
  },
  {
    "operationId": "updateEmployee",
    "method": "PATCH",
    "path": "/api/v1/hr/employees/{id}"
  },
  {
    "operationId": "listEmployeeAssignments",
    "method": "GET",
    "path": "/api/v1/hr/employees/{id}/assignments"
  },
  {
    "operationId": "createEmployeeAssignment",
    "method": "POST",
    "path": "/api/v1/hr/employees/{id}/assignments"
  },
  {
    "operationId": "resumeEmployeeCreation",
    "method": "POST",
    "path": "/api/v1/hr/employees/{id}/orchestration"
  },
  {
    "operationId": "employeeSalaryProfiles",
    "method": "GET",
    "path": "/api/v1/hr/employees/{id}/salary-profiles"
  },
  {
    "operationId": "orchestrateEmployeeCreation",
    "method": "POST",
    "path": "/api/v1/hr/employees/orchestration"
  },
  {
    "operationId": "listOnboardingCases",
    "method": "GET",
    "path": "/api/v1/hr/onboarding"
  },
  {
    "operationId": "createOnboardingCase",
    "method": "POST",
    "path": "/api/v1/hr/onboarding"
  },
  {
    "operationId": "getOnboardingCase",
    "method": "GET",
    "path": "/api/v1/hr/onboarding/{id}"
  },
  {
    "operationId": "acceptOnboardingApplication",
    "method": "POST",
    "path": "/api/v1/hr/onboarding/{id}/accept-application"
  },
  {
    "operationId": "executeOnboardingAction",
    "method": "POST",
    "path": "/api/v1/hr/onboarding/{id}/actions/{action}"
  },
  {
    "operationId": "orchestrateOnboardingEmployee",
    "method": "POST",
    "path": "/api/v1/hr/onboarding/{id}/employee-orchestration"
  },
  {
    "operationId": "searchHRRequests",
    "method": "GET",
    "path": "/api/v1/hr/requests"
  },
  {
    "operationId": "getHRRequest",
    "method": "GET",
    "path": "/api/v1/hr/requests/{id}"
  },
  {
    "operationId": "approveHRRequest",
    "method": "POST",
    "path": "/api/v1/hr/requests/{id}/approve"
  },
  {
    "operationId": "createHRRequestMessage",
    "method": "POST",
    "path": "/api/v1/hr/requests/{id}/messages"
  },
  {
    "operationId": "rejectHRRequest",
    "method": "POST",
    "path": "/api/v1/hr/requests/{id}/reject"
  },
  {
    "operationId": "submitOwnHRRequest",
    "method": "POST",
    "path": "/api/v1/hr/requests/self"
  },
  {
    "operationId": "listTerminationCases",
    "method": "GET",
    "path": "/api/v1/hr/terminations"
  },
  {
    "operationId": "createTerminationCase",
    "method": "POST",
    "path": "/api/v1/hr/terminations"
  },
  {
    "operationId": "getTerminationCase",
    "method": "GET",
    "path": "/api/v1/hr/terminations/{id}"
  },
  {
    "operationId": "approveTerminationCase",
    "method": "POST",
    "path": "/api/v1/hr/terminations/{id}/approve"
  },
  {
    "operationId": "executeTerminationCase",
    "method": "POST",
    "path": "/api/v1/hr/terminations/{id}/execute"
  },
  {
    "operationId": "getCompany",
    "method": "GET",
    "path": "/api/v1/ikal/company"
  },
  {
    "operationId": "updateCompany_1",
    "method": "PATCH",
    "path": "/api/v1/ikal/company"
  },
  {
    "operationId": "searchIntegrationAccounts",
    "method": "GET",
    "path": "/api/v1/integrations/accounts"
  },
  {
    "operationId": "createIntegrationAccount",
    "method": "POST",
    "path": "/api/v1/integrations/accounts"
  },
  {
    "operationId": "updateIntegrationAccount",
    "method": "PATCH",
    "path": "/api/v1/integrations/accounts/{id}"
  },
  {
    "operationId": "getIntegrationProviderHealth",
    "method": "GET",
    "path": "/api/v1/integrations/health"
  },
  {
    "operationId": "identityHealth",
    "method": "GET",
    "path": "/api/v1/integrations/identity/health"
  },
  {
    "operationId": "searchIntegrationInbox",
    "method": "GET",
    "path": "/api/v1/integrations/inbox"
  },
  {
    "operationId": "getIntegrationInboxEvent",
    "method": "GET",
    "path": "/api/v1/integrations/inbox/{id}"
  },
  {
    "operationId": "searchIntegrationOutbox",
    "method": "GET",
    "path": "/api/v1/integrations/outbox"
  },
  {
    "operationId": "getIntegrationOutboxEvent",
    "method": "GET",
    "path": "/api/v1/integrations/outbox/{id}"
  },
  {
    "operationId": "deadLetterIntegrationOutboxEvent",
    "method": "POST",
    "path": "/api/v1/integrations/outbox/{id}/dead-letter"
  },
  {
    "operationId": "retryIntegrationOutboxEvent",
    "method": "POST",
    "path": "/api/v1/integrations/outbox/{id}/retry"
  },
  {
    "operationId": "searchIntegrationProviders",
    "method": "GET",
    "path": "/api/v1/integrations/providers"
  },
  {
    "operationId": "getInventoryBalances",
    "method": "GET",
    "path": "/api/v1/inventory/balances"
  },
  {
    "operationId": "searchStockCounts",
    "method": "GET",
    "path": "/api/v1/inventory/counts"
  },
  {
    "operationId": "startStockCount",
    "method": "POST",
    "path": "/api/v1/inventory/counts"
  },
  {
    "operationId": "completeStockCount",
    "method": "POST",
    "path": "/api/v1/inventory/counts/{id}/complete"
  },
  {
    "operationId": "recordStockCountLine",
    "method": "POST",
    "path": "/api/v1/inventory/counts/{id}/lines"
  },
  {
    "operationId": "searchInventoryItems",
    "method": "GET",
    "path": "/api/v1/inventory/items"
  },
  {
    "operationId": "createInventoryItem",
    "method": "POST",
    "path": "/api/v1/inventory/items"
  },
  {
    "operationId": "getInventoryItem",
    "method": "GET",
    "path": "/api/v1/inventory/items/{id}"
  },
  {
    "operationId": "updateInventoryItem",
    "method": "PATCH",
    "path": "/api/v1/inventory/items/{id}"
  },
  {
    "operationId": "searchStorageLocations",
    "method": "GET",
    "path": "/api/v1/inventory/locations"
  },
  {
    "operationId": "createStorageLocation",
    "method": "POST",
    "path": "/api/v1/inventory/locations"
  },
  {
    "operationId": "updateStorageLocation",
    "method": "PATCH",
    "path": "/api/v1/inventory/locations/{id}"
  },
  {
    "operationId": "searchInventoryLots",
    "method": "GET",
    "path": "/api/v1/inventory/lots"
  },
  {
    "operationId": "createInventoryLot",
    "method": "POST",
    "path": "/api/v1/inventory/lots"
  },
  {
    "operationId": "updateInventoryLot",
    "method": "PATCH",
    "path": "/api/v1/inventory/lots/{id}"
  },
  {
    "operationId": "searchStockMovements",
    "method": "GET",
    "path": "/api/v1/inventory/movements"
  },
  {
    "operationId": "createStockAdjustment",
    "method": "POST",
    "path": "/api/v1/inventory/movements/adjustments"
  },
  {
    "operationId": "transferStock",
    "method": "POST",
    "path": "/api/v1/inventory/movements/transfers"
  },
  {
    "operationId": "searchKitchens",
    "method": "GET",
    "path": "/api/v1/kitchens"
  },
  {
    "operationId": "createKitchen",
    "method": "POST",
    "path": "/api/v1/kitchens"
  },
  {
    "operationId": "getKitchen",
    "method": "GET",
    "path": "/api/v1/kitchens/{id}"
  },
  {
    "operationId": "updateKitchen",
    "method": "PATCH",
    "path": "/api/v1/kitchens/{id}"
  },
  {
    "operationId": "activateKitchen",
    "method": "POST",
    "path": "/api/v1/kitchens/{id}/activate"
  },
  {
    "operationId": "deactivateKitchen",
    "method": "POST",
    "path": "/api/v1/kitchens/{id}/deactivate"
  },
  {
    "operationId": "listStations",
    "method": "GET",
    "path": "/api/v1/kitchens/{id}/stations"
  },
  {
    "operationId": "createStation",
    "method": "POST",
    "path": "/api/v1/kitchens/{id}/stations"
  },
  {
    "operationId": "updateStation",
    "method": "PATCH",
    "path": "/api/v1/kitchens/{id}/stations/{stationId}"
  },
  {
    "operationId": "deactivateStation",
    "method": "POST",
    "path": "/api/v1/kitchens/{id}/stations/{stationId}/deactivate"
  },
  {
    "operationId": "searchLegalEntities",
    "method": "GET",
    "path": "/api/v1/legal-entities"
  },
  {
    "operationId": "createLegalEntity",
    "method": "POST",
    "path": "/api/v1/legal-entities"
  },
  {
    "operationId": "getLegalEntity",
    "method": "GET",
    "path": "/api/v1/legal-entities/{id}"
  },
  {
    "operationId": "updateLegalEntity",
    "method": "PATCH",
    "path": "/api/v1/legal-entities/{id}"
  },
  {
    "operationId": "activateLegalEntity",
    "method": "POST",
    "path": "/api/v1/legal-entities/{id}/activate"
  },
  {
    "operationId": "deactivateLegalEntity",
    "method": "POST",
    "path": "/api/v1/legal-entities/{id}/deactivate"
  },
  {
    "operationId": "getManagementLoyaltyAccount",
    "method": "GET",
    "path": "/api/v1/loyalty/accounts/{customerId}"
  },
  {
    "operationId": "adjustLoyaltyPoints",
    "method": "POST",
    "path": "/api/v1/loyalty/accounts/{customerId}/adjustments"
  },
  {
    "operationId": "recordLoyaltyEarning",
    "method": "POST",
    "path": "/api/v1/loyalty/accounts/{customerId}/earn"
  },
  {
    "operationId": "recordLoyaltyRedemption",
    "method": "POST",
    "path": "/api/v1/loyalty/accounts/{customerId}/redeem"
  },
  {
    "operationId": "recordLoyaltyRefund",
    "method": "POST",
    "path": "/api/v1/loyalty/accounts/{customerId}/refund"
  },
  {
    "operationId": "searchLoyaltyCustomers",
    "method": "GET",
    "path": "/api/v1/loyalty/customers"
  },
  {
    "operationId": "runLoyaltyExpiry",
    "method": "POST",
    "path": "/api/v1/loyalty/expiry/run"
  },
  {
    "operationId": "reconcileLoyaltyWallet",
    "method": "GET",
    "path": "/api/v1/loyalty/reconciliation/{customerId}"
  },
  {
    "operationId": "searchLoyaltyRules",
    "method": "GET",
    "path": "/api/v1/loyalty/rules"
  },
  {
    "operationId": "createLoyaltyRule",
    "method": "POST",
    "path": "/api/v1/loyalty/rules"
  },
  {
    "operationId": "getLoyaltyRule",
    "method": "GET",
    "path": "/api/v1/loyalty/rules/{id}"
  },
  {
    "operationId": "updateLoyaltyRule",
    "method": "PATCH",
    "path": "/api/v1/loyalty/rules/{id}"
  },
  {
    "operationId": "activateLoyaltyRule",
    "method": "POST",
    "path": "/api/v1/loyalty/rules/{id}/activate"
  },
  {
    "operationId": "deactivateLoyaltyRule",
    "method": "POST",
    "path": "/api/v1/loyalty/rules/{id}/deactivate"
  },
  {
    "operationId": "listLoyaltyTiers",
    "method": "GET",
    "path": "/api/v1/loyalty/tiers"
  },
  {
    "operationId": "createLoyaltyTier",
    "method": "POST",
    "path": "/api/v1/loyalty/tiers"
  },
  {
    "operationId": "updateLoyaltyTier",
    "method": "PATCH",
    "path": "/api/v1/loyalty/tiers/{id}"
  },
  {
    "operationId": "searchItems",
    "method": "GET",
    "path": "/api/v1/menu/items"
  },
  {
    "operationId": "createItem",
    "method": "POST",
    "path": "/api/v1/menu/items"
  },
  {
    "operationId": "getItem",
    "method": "GET",
    "path": "/api/v1/menu/items/{id}"
  },
  {
    "operationId": "updateItem",
    "method": "PATCH",
    "path": "/api/v1/menu/items/{id}"
  },
  {
    "operationId": "activateItem",
    "method": "POST",
    "path": "/api/v1/menu/items/{id}/activate"
  },
  {
    "operationId": "listItemAvailability",
    "method": "GET",
    "path": "/api/v1/menu/items/{id}/availability"
  },
  {
    "operationId": "setAvailability",
    "method": "POST",
    "path": "/api/v1/menu/items/{id}/availability"
  },
  {
    "operationId": "replaceAvailability",
    "method": "PUT",
    "path": "/api/v1/menu/items/{id}/availability"
  },
  {
    "operationId": "clarify",
    "method": "POST",
    "path": "/api/v1/menu/items/{id}/clarifications"
  },
  {
    "operationId": "markInactive",
    "method": "POST",
    "path": "/api/v1/menu/items/{id}/deactivate"
  },
  {
    "operationId": "previewMenuItem",
    "method": "GET",
    "path": "/api/v1/menu/items/{id}/preview"
  },
  {
    "operationId": "listPrices",
    "method": "GET",
    "path": "/api/v1/menu/items/{id}/prices"
  },
  {
    "operationId": "createPrice",
    "method": "POST",
    "path": "/api/v1/menu/items/{id}/prices"
  },
  {
    "operationId": "getPriceContext",
    "method": "GET",
    "path": "/api/v1/menu/items/{id}/prices/context"
  },
  {
    "operationId": "effectivePrice",
    "method": "GET",
    "path": "/api/v1/menu/items/{id}/prices/effective"
  },
  {
    "operationId": "listPriceHistory",
    "method": "GET",
    "path": "/api/v1/menu/items/{id}/prices/history"
  },
  {
    "operationId": "listItemModifierGroupAssignments",
    "method": "GET",
    "path": "/api/v1/menu/items/{itemId}/modifier-groups"
  },
  {
    "operationId": "assignModifierGroupToItem",
    "method": "POST",
    "path": "/api/v1/menu/items/{itemId}/modifier-groups"
  },
  {
    "operationId": "unassignModifierGroupFromItem",
    "method": "DELETE",
    "path": "/api/v1/menu/items/{itemId}/modifier-groups/{groupId}"
  },
  {
    "operationId": "listItemSpecificationGroupAssignments",
    "method": "GET",
    "path": "/api/v1/menu/items/{itemId}/specification-groups"
  },
  {
    "operationId": "unassignSpecificationGroupFromItem",
    "method": "DELETE",
    "path": "/api/v1/menu/items/{itemId}/specification-groups/{groupId}"
  },
  {
    "operationId": "assignSpecificationGroupToItem",
    "method": "POST",
    "path": "/api/v1/menu/items/{itemId}/specification-groups/{groupId}"
  },
  {
    "operationId": "specifications",
    "method": "GET",
    "path": "/api/v1/menu/items/{itemId}/specifications"
  },
  {
    "operationId": "createSpecification",
    "method": "POST",
    "path": "/api/v1/menu/items/{itemId}/specifications"
  },
  {
    "operationId": "getPrice",
    "method": "GET",
    "path": "/api/v1/menu/items/prices/{priceId}"
  },
  {
    "operationId": "updatePrice",
    "method": "PATCH",
    "path": "/api/v1/menu/items/prices/{priceId}"
  },
  {
    "operationId": "deactivatePrice",
    "method": "POST",
    "path": "/api/v1/menu/items/prices/{priceId}/deactivate"
  },
  {
    "operationId": "searchModifierGroups",
    "method": "GET",
    "path": "/api/v1/menu/modifier-groups"
  },
  {
    "operationId": "createModifierGroup",
    "method": "POST",
    "path": "/api/v1/menu/modifier-groups"
  },
  {
    "operationId": "listModifierOptions",
    "method": "GET",
    "path": "/api/v1/menu/modifier-groups/{groupId}/options"
  },
  {
    "operationId": "createModifierOption",
    "method": "POST",
    "path": "/api/v1/menu/modifier-groups/{groupId}/options"
  },
  {
    "operationId": "deleteModifierGroup",
    "method": "DELETE",
    "path": "/api/v1/menu/modifier-groups/{id}"
  },
  {
    "operationId": "getModifierGroup",
    "method": "GET",
    "path": "/api/v1/menu/modifier-groups/{id}"
  },
  {
    "operationId": "updateModifierGroup",
    "method": "PATCH",
    "path": "/api/v1/menu/modifier-groups/{id}"
  },
  {
    "operationId": "transitionModifierGroup",
    "method": "POST",
    "path": "/api/v1/menu/modifier-groups/{id}/{action}"
  },
  {
    "operationId": "deleteModifierOption",
    "method": "DELETE",
    "path": "/api/v1/menu/modifier-options/{id}"
  },
  {
    "operationId": "updateModifierOption",
    "method": "PATCH",
    "path": "/api/v1/menu/modifier-options/{id}"
  },
  {
    "operationId": "transitionModifierOption",
    "method": "POST",
    "path": "/api/v1/menu/modifier-options/{id}/{action}"
  },
  {
    "operationId": "deleteSpecificationGroupOption",
    "method": "DELETE",
    "path": "/api/v1/menu/specification-group-options/{id}"
  },
  {
    "operationId": "updateSpecificationGroupOption",
    "method": "PATCH",
    "path": "/api/v1/menu/specification-group-options/{id}"
  },
  {
    "operationId": "transitionSpecificationGroupOption",
    "method": "POST",
    "path": "/api/v1/menu/specification-group-options/{id}/{action}"
  },
  {
    "operationId": "searchSpecificationGroups",
    "method": "GET",
    "path": "/api/v1/menu/specification-groups"
  },
  {
    "operationId": "createSpecificationGroup",
    "method": "POST",
    "path": "/api/v1/menu/specification-groups"
  },
  {
    "operationId": "deleteSpecificationGroup",
    "method": "DELETE",
    "path": "/api/v1/menu/specification-groups/{id}"
  },
  {
    "operationId": "getSpecificationGroup",
    "method": "GET",
    "path": "/api/v1/menu/specification-groups/{id}"
  },
  {
    "operationId": "updateSpecificationGroup",
    "method": "PATCH",
    "path": "/api/v1/menu/specification-groups/{id}"
  },
  {
    "operationId": "transitionSpecificationGroup",
    "method": "POST",
    "path": "/api/v1/menu/specification-groups/{id}/{action}"
  },
  {
    "operationId": "listSpecificationGroupOptions",
    "method": "GET",
    "path": "/api/v1/menu/specification-groups/{id}/options"
  },
  {
    "operationId": "createSpecificationGroupOption",
    "method": "POST",
    "path": "/api/v1/menu/specification-groups/{id}/options"
  },
  {
    "operationId": "reorderSpecificationGroupOptions",
    "method": "POST",
    "path": "/api/v1/menu/specification-groups/{id}/options/reorder"
  },
  {
    "operationId": "deleteSpecificationOption",
    "method": "DELETE",
    "path": "/api/v1/menu/specification-options/{id}"
  },
  {
    "operationId": "updateSpecificationOption",
    "method": "PATCH",
    "path": "/api/v1/menu/specification-options/{id}"
  },
  {
    "operationId": "deleteSpecification",
    "method": "DELETE",
    "path": "/api/v1/menu/specifications/{id}"
  },
  {
    "operationId": "specification",
    "method": "GET",
    "path": "/api/v1/menu/specifications/{id}"
  },
  {
    "operationId": "updateSpecification",
    "method": "PATCH",
    "path": "/api/v1/menu/specifications/{id}"
  },
  {
    "operationId": "specificationOptions",
    "method": "GET",
    "path": "/api/v1/menu/specifications/{id}/options"
  },
  {
    "operationId": "createSpecificationOption",
    "method": "POST",
    "path": "/api/v1/menu/specifications/{id}/options"
  },
  {
    "operationId": "reorderSpecificationOptions",
    "method": "POST",
    "path": "/api/v1/menu/specifications/{id}/options/reorder"
  },
  {
    "operationId": "searchMenus",
    "method": "GET",
    "path": "/api/v1/menus"
  },
  {
    "operationId": "createMenu",
    "method": "POST",
    "path": "/api/v1/menus"
  },
  {
    "operationId": "getMenu",
    "method": "GET",
    "path": "/api/v1/menus/{id}"
  },
  {
    "operationId": "updateMenu",
    "method": "PATCH",
    "path": "/api/v1/menus/{id}"
  },
  {
    "operationId": "activateMenu",
    "method": "POST",
    "path": "/api/v1/menus/{id}/activate"
  },
  {
    "operationId": "searchMenuCategories",
    "method": "GET",
    "path": "/api/v1/menus/{id}/categories"
  },
  {
    "operationId": "createMenuCategory",
    "method": "POST",
    "path": "/api/v1/menus/{id}/categories"
  },
  {
    "operationId": "getMenuCategory",
    "method": "GET",
    "path": "/api/v1/menus/{id}/categories/{categoryId}"
  },
  {
    "operationId": "updateMenuCategory",
    "method": "PATCH",
    "path": "/api/v1/menus/{id}/categories/{categoryId}"
  },
  {
    "operationId": "activateMenuCategory",
    "method": "POST",
    "path": "/api/v1/menus/{id}/categories/{categoryId}/activate"
  },
  {
    "operationId": "deactivateMenuCategory",
    "method": "POST",
    "path": "/api/v1/menus/{id}/categories/{categoryId}/deactivate"
  },
  {
    "operationId": "reorderMenuCategories",
    "method": "POST",
    "path": "/api/v1/menus/{id}/categories/reorder"
  },
  {
    "operationId": "deactivateMenu",
    "method": "POST",
    "path": "/api/v1/menus/{id}/deactivate"
  },
  {
    "operationId": "searchNotifications",
    "method": "GET",
    "path": "/api/v1/notifications"
  },
  {
    "operationId": "getNotificationDeliveries",
    "method": "GET",
    "path": "/api/v1/notifications/{id}/deliveries"
  },
  {
    "operationId": "retryNotificationDelivery",
    "method": "POST",
    "path": "/api/v1/notifications/{id}/retry"
  },
  {
    "operationId": "sendNotification",
    "method": "POST",
    "path": "/api/v1/notifications/send"
  },
  {
    "operationId": "searchNotificationTemplates",
    "method": "GET",
    "path": "/api/v1/notifications/templates"
  },
  {
    "operationId": "createNotificationTemplate",
    "method": "POST",
    "path": "/api/v1/notifications/templates"
  },
  {
    "operationId": "getNotificationTemplate",
    "method": "GET",
    "path": "/api/v1/notifications/templates/{id}"
  },
  {
    "operationId": "updateNotificationTemplate",
    "method": "PATCH",
    "path": "/api/v1/notifications/templates/{id}"
  },
  {
    "operationId": "previewNotificationTemplate",
    "method": "POST",
    "path": "/api/v1/notifications/templates/{id}/preview"
  },
  {
    "operationId": "searchOrders",
    "method": "GET",
    "path": "/api/v1/orders"
  },
  {
    "operationId": "createCashierOrder",
    "method": "POST",
    "path": "/api/v1/orders"
  },
  {
    "operationId": "getOrder",
    "method": "GET",
    "path": "/api/v1/orders/{id}"
  },
  {
    "operationId": "accept",
    "method": "POST",
    "path": "/api/v1/orders/{id}/accept"
  },
  {
    "operationId": "getAllowedActions",
    "method": "GET",
    "path": "/api/v1/orders/{id}/allowed-actions"
  },
  {
    "operationId": "cancel",
    "method": "POST",
    "path": "/api/v1/orders/{id}/cancel"
  },
  {
    "operationId": "complete_1",
    "method": "POST",
    "path": "/api/v1/orders/{id}/complete"
  },
  {
    "operationId": "history",
    "method": "GET",
    "path": "/api/v1/orders/{id}/history"
  },
  {
    "operationId": "markOutForDelivery",
    "method": "POST",
    "path": "/api/v1/orders/{id}/out-for-delivery"
  },
  {
    "operationId": "markPreparing",
    "method": "POST",
    "path": "/api/v1/orders/{id}/preparing"
  },
  {
    "operationId": "markReady",
    "method": "POST",
    "path": "/api/v1/orders/{id}/ready"
  },
  {
    "operationId": "rejectRefund",
    "method": "POST",
    "path": "/api/v1/orders/{id}/refund-reject"
  },
  {
    "operationId": "refund",
    "method": "POST",
    "path": "/api/v1/orders/{id}/refund-request"
  },
  {
    "operationId": "sendToKitchen",
    "method": "POST",
    "path": "/api/v1/orders/{id}/send-to-kitchen"
  },
  {
    "operationId": "getCashierMenu",
    "method": "GET",
    "path": "/api/v1/orders/cashier-menu"
  },
  {
    "operationId": "company",
    "method": "GET",
    "path": "/api/v1/organization/company"
  },
  {
    "operationId": "updateCompany",
    "method": "PATCH",
    "path": "/api/v1/organization/company"
  },
  {
    "operationId": "getCostCentres",
    "method": "GET",
    "path": "/api/v1/organization/cost-centres"
  },
  {
    "operationId": "createCostCentre",
    "method": "POST",
    "path": "/api/v1/organization/cost-centres"
  },
  {
    "operationId": "getCostCentre",
    "method": "GET",
    "path": "/api/v1/organization/cost-centres/{id}"
  },
  {
    "operationId": "updateCostCentre",
    "method": "PATCH",
    "path": "/api/v1/organization/cost-centres/{id}"
  },
  {
    "operationId": "activateCostCentre",
    "method": "POST",
    "path": "/api/v1/organization/cost-centres/{id}/activate"
  },
  {
    "operationId": "deactivateCostCentre",
    "method": "POST",
    "path": "/api/v1/organization/cost-centres/{id}/deactivate"
  },
  {
    "operationId": "getDepartments",
    "method": "GET",
    "path": "/api/v1/organization/departments"
  },
  {
    "operationId": "createDepartment",
    "method": "POST",
    "path": "/api/v1/organization/departments"
  },
  {
    "operationId": "getDepartment",
    "method": "GET",
    "path": "/api/v1/organization/departments/{id}"
  },
  {
    "operationId": "updateDepartment",
    "method": "PATCH",
    "path": "/api/v1/organization/departments/{id}"
  },
  {
    "operationId": "activateDepartment",
    "method": "POST",
    "path": "/api/v1/organization/departments/{id}/activate"
  },
  {
    "operationId": "deactivateDepartment",
    "method": "POST",
    "path": "/api/v1/organization/departments/{id}/deactivate"
  },
  {
    "operationId": "searchOutlets",
    "method": "GET",
    "path": "/api/v1/outlets"
  },
  {
    "operationId": "createOutlet",
    "method": "POST",
    "path": "/api/v1/outlets"
  },
  {
    "operationId": "getOutlet",
    "method": "GET",
    "path": "/api/v1/outlets/{id}"
  },
  {
    "operationId": "updateOutlet",
    "method": "PATCH",
    "path": "/api/v1/outlets/{id}"
  },
  {
    "operationId": "activateOutlet",
    "method": "POST",
    "path": "/api/v1/outlets/{id}/activate"
  },
  {
    "operationId": "deactivateOutlet",
    "method": "POST",
    "path": "/api/v1/outlets/{id}/deactivate"
  },
  {
    "operationId": "getHours",
    "method": "GET",
    "path": "/api/v1/outlets/{id}/hours"
  },
  {
    "operationId": "replaceHours",
    "method": "PUT",
    "path": "/api/v1/outlets/{id}/hours"
  },
  {
    "operationId": "listServiceAreas",
    "method": "GET",
    "path": "/api/v1/outlets/{id}/service-areas"
  },
  {
    "operationId": "createServiceArea",
    "method": "POST",
    "path": "/api/v1/outlets/{id}/service-areas"
  },
  {
    "operationId": "deleteServiceArea",
    "method": "DELETE",
    "path": "/api/v1/outlets/{id}/service-areas/{areaId}"
  },
  {
    "operationId": "updateServiceArea",
    "method": "PATCH",
    "path": "/api/v1/outlets/{id}/service-areas/{areaId}"
  },
  {
    "operationId": "searchManagementPayments",
    "method": "GET",
    "path": "/api/v1/payments"
  },
  {
    "operationId": "getManagementPayment",
    "method": "GET",
    "path": "/api/v1/payments/{id}"
  },
  {
    "operationId": "markManagementPaymentFailed",
    "method": "POST",
    "path": "/api/v1/payments/{id}/mark-failed"
  },
  {
    "operationId": "refundManagementPayment",
    "method": "POST",
    "path": "/api/v1/payments/{id}/refunds"
  },
  {
    "operationId": "retryManagementPayment",
    "method": "POST",
    "path": "/api/v1/payments/{id}/retry"
  },
  {
    "operationId": "verifyManagementPayment",
    "method": "POST",
    "path": "/api/v1/payments/{id}/verify"
  },
  {
    "operationId": "searchAdvancePaymentRequests",
    "method": "GET",
    "path": "/api/v1/payroll/advances"
  },
  {
    "operationId": "createAdvancePaymentRequest",
    "method": "POST",
    "path": "/api/v1/payroll/advances"
  },
  {
    "operationId": "approveAdvancePaymentRequest",
    "method": "POST",
    "path": "/api/v1/payroll/advances/{id}/approve"
  },
  {
    "operationId": "searchEndOfServiceCalculations",
    "method": "GET",
    "path": "/api/v1/payroll/eos"
  },
  {
    "operationId": "calculateEndOfService",
    "method": "POST",
    "path": "/api/v1/payroll/eos/{employeeId}/calculate"
  },
  {
    "operationId": "previewEndOfService",
    "method": "GET",
    "path": "/api/v1/payroll/eos/{employeeId}/preview"
  },
  {
    "operationId": "searchPayrollRuns",
    "method": "GET",
    "path": "/api/v1/payroll/runs"
  },
  {
    "operationId": "createPayrollRun",
    "method": "POST",
    "path": "/api/v1/payroll/runs"
  },
  {
    "operationId": "getPayrollRun",
    "method": "GET",
    "path": "/api/v1/payroll/runs/{id}"
  },
  {
    "operationId": "approvePayrollRun",
    "method": "POST",
    "path": "/api/v1/payroll/runs/{id}/approve"
  },
  {
    "operationId": "calculatePayrollRun",
    "method": "POST",
    "path": "/api/v1/payroll/runs/{id}/calculate"
  },
  {
    "operationId": "postPayrollRun",
    "method": "POST",
    "path": "/api/v1/payroll/runs/{id}/post"
  },
  {
    "operationId": "submitPayrollRun",
    "method": "POST",
    "path": "/api/v1/payroll/runs/{id}/submit"
  },
  {
    "operationId": "searchSalaryProfiles",
    "method": "GET",
    "path": "/api/v1/payroll/salary-profiles"
  },
  {
    "operationId": "createSalaryProfile",
    "method": "POST",
    "path": "/api/v1/payroll/salary-profiles"
  },
  {
    "operationId": "updateSalaryProfile",
    "method": "PATCH",
    "path": "/api/v1/payroll/salary-profiles/{id}"
  },
  {
    "operationId": "searchPlatformOrders",
    "method": "GET",
    "path": "/api/v1/platform-orders"
  },
  {
    "operationId": "getPlatformOrderPayload",
    "method": "GET",
    "path": "/api/v1/platform-orders/{id}"
  },
  {
    "operationId": "mapPlatformOrderPayload",
    "method": "POST",
    "path": "/api/v1/platform-orders/{id}/map"
  },
  {
    "operationId": "reprocessPlatformOrderPayload",
    "method": "POST",
    "path": "/api/v1/platform-orders/{id}/reprocess"
  },
  {
    "operationId": "listProducts",
    "method": "GET",
    "path": "/api/v1/products"
  },
  {
    "operationId": "createProduct",
    "method": "POST",
    "path": "/api/v1/products"
  },
  {
    "operationId": "getProduct",
    "method": "GET",
    "path": "/api/v1/products/{id}"
  },
  {
    "operationId": "updateProduct",
    "method": "PATCH",
    "path": "/api/v1/products/{id}"
  },
  {
    "operationId": "listProductAllergens",
    "method": "GET",
    "path": "/api/v1/products/{id}/allergens"
  },
  {
    "operationId": "replaceProductAllergens",
    "method": "PUT",
    "path": "/api/v1/products/{id}/allergens"
  },
  {
    "operationId": "listProductRecipes",
    "method": "GET",
    "path": "/api/v1/products/{id}/recipes"
  },
  {
    "operationId": "createProductRecipe",
    "method": "POST",
    "path": "/api/v1/products/{id}/recipes"
  },
  {
    "operationId": "listProductVariants",
    "method": "GET",
    "path": "/api/v1/products/{id}/variants"
  },
  {
    "operationId": "createProductVariant",
    "method": "POST",
    "path": "/api/v1/products/{id}/variants"
  },
  {
    "operationId": "updateProductVariant",
    "method": "PATCH",
    "path": "/api/v1/products/{id}/variants/{variantId}"
  },
  {
    "operationId": "listAllergens",
    "method": "GET",
    "path": "/api/v1/products/allergens"
  },
  {
    "operationId": "listProductCategories",
    "method": "GET",
    "path": "/api/v1/products/categories"
  },
  {
    "operationId": "createProductCategory",
    "method": "POST",
    "path": "/api/v1/products/categories"
  },
  {
    "operationId": "updateProductCategory",
    "method": "PATCH",
    "path": "/api/v1/products/categories/{id}"
  },
  {
    "operationId": "searchPromotionCampaigns",
    "method": "GET",
    "path": "/api/v1/promotions"
  },
  {
    "operationId": "createPromotionCampaign",
    "method": "POST",
    "path": "/api/v1/promotions"
  },
  {
    "operationId": "getPromotionCampaign",
    "method": "GET",
    "path": "/api/v1/promotions/{id}"
  },
  {
    "operationId": "updatePromotionCampaign",
    "method": "PATCH",
    "path": "/api/v1/promotions/{id}"
  },
  {
    "operationId": "deactivatePromotionCampaign",
    "method": "POST",
    "path": "/api/v1/promotions/{id}/deactivate"
  },
  {
    "operationId": "publishPromotionCampaign",
    "method": "POST",
    "path": "/api/v1/promotions/{id}/publish"
  },
  {
    "operationId": "simulatePromotionCampaign",
    "method": "POST",
    "path": "/api/v1/promotions/{id}/simulate"
  },
  {
    "operationId": "getPromotionCampaignOptions",
    "method": "GET",
    "path": "/api/v1/promotions/options"
  },
  {
    "operationId": "listBrands",
    "method": "GET",
    "path": "/api/v1/public/brands"
  },
  {
    "operationId": "getBrand_1",
    "method": "GET",
    "path": "/api/v1/public/brands/{brandCode}"
  },
  {
    "operationId": "get_3",
    "method": "GET",
    "path": "/api/v1/public/brands/{brandCode}/contact"
  },
  {
    "operationId": "listPublicHeroImages",
    "method": "GET",
    "path": "/api/v1/public/brands/{brandCode}/hero-images"
  },
  {
    "operationId": "getBrandMenu",
    "method": "GET",
    "path": "/api/v1/public/brands/{brandCode}/menu"
  },
  {
    "operationId": "getBrandOutlets",
    "method": "GET",
    "path": "/api/v1/public/brands/{brandCode}/outlets"
  },
  {
    "operationId": "submit_1",
    "method": "POST",
    "path": "/api/v1/public/contact-messages"
  },
  {
    "operationId": "content",
    "method": "GET",
    "path": "/api/v1/public/hero-images/{id}/content"
  },
  {
    "operationId": "submit",
    "method": "POST",
    "path": "/api/v1/public/job-applications"
  },
  {
    "operationId": "create",
    "method": "POST",
    "path": "/api/v1/public/job-applications/cv/upload-request"
  },
  {
    "operationId": "complete",
    "method": "POST",
    "path": "/api/v1/public/job-applications/cv/upload-request/{id}/complete"
  },
  {
    "operationId": "list_5",
    "method": "GET",
    "path": "/api/v1/public/jobs"
  },
  {
    "operationId": "get_2",
    "method": "GET",
    "path": "/api/v1/public/jobs/{id}"
  },
  {
    "operationId": "listLegalDocuments_1",
    "method": "GET",
    "path": "/api/v1/public/legal-documents"
  },
  {
    "operationId": "getLegalDocument",
    "method": "GET",
    "path": "/api/v1/public/legal-documents/{type}"
  },
  {
    "operationId": "searchSaudiCities",
    "method": "GET",
    "path": "/api/v1/public/locations/cities"
  },
  {
    "operationId": "getSaudiCity",
    "method": "GET",
    "path": "/api/v1/public/locations/cities/{cityId}"
  },
  {
    "operationId": "searchSaudiNeighborhoods",
    "method": "GET",
    "path": "/api/v1/public/locations/cities/{cityId}/neighborhoods"
  },
  {
    "operationId": "getPublicMenuCategoryIcon",
    "method": "GET",
    "path": "/api/v1/public/menu-categories/{id}/icon"
  },
  {
    "operationId": "getMenuItem",
    "method": "GET",
    "path": "/api/v1/public/menu-items/{id}"
  },
  {
    "operationId": "getPublicMenuItemImage",
    "method": "GET",
    "path": "/api/v1/public/menu-items/{id}/image"
  },
  {
    "operationId": "getRatings",
    "method": "GET",
    "path": "/api/v1/public/menu-items/{id}/ratings"
  },
  {
    "operationId": "list_4",
    "method": "GET",
    "path": "/api/v1/public/offers"
  },
  {
    "operationId": "getPage",
    "method": "GET",
    "path": "/api/v1/public/pages/{slug}"
  },
  {
    "operationId": "searchPurchasingInventoryDestinations",
    "method": "GET",
    "path": "/api/v1/purchasing/inventory-destinations"
  },
  {
    "operationId": "searchPurchasingItems",
    "method": "GET",
    "path": "/api/v1/purchasing/items"
  },
  {
    "operationId": "searchPurchaseOrders",
    "method": "GET",
    "path": "/api/v1/purchasing/orders"
  },
  {
    "operationId": "createPurchaseOrder",
    "method": "POST",
    "path": "/api/v1/purchasing/orders"
  },
  {
    "operationId": "getPurchaseOrder",
    "method": "GET",
    "path": "/api/v1/purchasing/orders/{id}"
  },
  {
    "operationId": "updatePurchaseOrder",
    "method": "PATCH",
    "path": "/api/v1/purchasing/orders/{id}"
  },
  {
    "operationId": "approvePurchaseOrder",
    "method": "POST",
    "path": "/api/v1/purchasing/orders/{id}/approve"
  },
  {
    "operationId": "cancelPurchaseOrder",
    "method": "POST",
    "path": "/api/v1/purchasing/orders/{id}/cancel"
  },
  {
    "operationId": "receiveGoods",
    "method": "POST",
    "path": "/api/v1/purchasing/orders/{id}/receipts"
  },
  {
    "operationId": "submitPurchaseOrder",
    "method": "POST",
    "path": "/api/v1/purchasing/orders/{id}/submit"
  },
  {
    "operationId": "searchGoodsReceipts",
    "method": "GET",
    "path": "/api/v1/purchasing/receipts"
  },
  {
    "operationId": "getGoodsReceipt",
    "method": "GET",
    "path": "/api/v1/purchasing/receipts/{id}"
  },
  {
    "operationId": "searchSuppliers",
    "method": "GET",
    "path": "/api/v1/purchasing/suppliers"
  },
  {
    "operationId": "createSupplier",
    "method": "POST",
    "path": "/api/v1/purchasing/suppliers"
  },
  {
    "operationId": "getSupplier",
    "method": "GET",
    "path": "/api/v1/purchasing/suppliers/{id}"
  },
  {
    "operationId": "updateSupplier",
    "method": "PATCH",
    "path": "/api/v1/purchasing/suppliers/{id}"
  },
  {
    "operationId": "searchRatings",
    "method": "GET",
    "path": "/api/v1/ratings"
  },
  {
    "operationId": "getRating",
    "method": "GET",
    "path": "/api/v1/ratings/{id}"
  },
  {
    "operationId": "hideRating",
    "method": "POST",
    "path": "/api/v1/ratings/{id}/hide"
  },
  {
    "operationId": "publishRating",
    "method": "POST",
    "path": "/api/v1/ratings/{id}/publish"
  },
  {
    "operationId": "rejectRating",
    "method": "POST",
    "path": "/api/v1/ratings/{id}/reject"
  },
  {
    "operationId": "searchRecruitmentApplications",
    "method": "GET",
    "path": "/api/v1/recruitment/applications"
  },
  {
    "operationId": "getRecruitmentApplication",
    "method": "GET",
    "path": "/api/v1/recruitment/applications/{id}"
  },
  {
    "operationId": "listApplicationInterviews",
    "method": "GET",
    "path": "/api/v1/recruitment/applications/{id}/interviews"
  },
  {
    "operationId": "createApplicationInterview",
    "method": "POST",
    "path": "/api/v1/recruitment/applications/{id}/interviews"
  },
  {
    "operationId": "sendApplicantCommunication",
    "method": "POST",
    "path": "/api/v1/recruitment/applications/{id}/messages"
  },
  {
    "operationId": "applicationNotes",
    "method": "GET",
    "path": "/api/v1/recruitment/applications/{id}/notes"
  },
  {
    "operationId": "createApplicationNote",
    "method": "POST",
    "path": "/api/v1/recruitment/applications/{id}/notes"
  },
  {
    "operationId": "changeRecruitmentApplicationStatus",
    "method": "POST",
    "path": "/api/v1/recruitment/applications/{id}/status"
  },
  {
    "operationId": "updateApplicationInterview",
    "method": "PATCH",
    "path": "/api/v1/recruitment/interviews/{id}"
  },
  {
    "operationId": "listRecruitmentJobs",
    "method": "GET",
    "path": "/api/v1/recruitment/jobs"
  },
  {
    "operationId": "createRecruitmentJob",
    "method": "POST",
    "path": "/api/v1/recruitment/jobs"
  },
  {
    "operationId": "getRecruitmentJob",
    "method": "GET",
    "path": "/api/v1/recruitment/jobs/{id}"
  },
  {
    "operationId": "updateRecruitmentJob",
    "method": "PATCH",
    "path": "/api/v1/recruitment/jobs/{id}"
  },
  {
    "operationId": "archiveRecruitmentJob",
    "method": "POST",
    "path": "/api/v1/recruitment/jobs/{id}/archive"
  },
  {
    "operationId": "closeRecruitmentJob",
    "method": "POST",
    "path": "/api/v1/recruitment/jobs/{id}/close"
  },
  {
    "operationId": "previewRecruitmentJob",
    "method": "GET",
    "path": "/api/v1/recruitment/jobs/{id}/preview"
  },
  {
    "operationId": "publishRecruitmentJob",
    "method": "POST",
    "path": "/api/v1/recruitment/jobs/{id}/publish"
  },
  {
    "operationId": "listJobQuestions",
    "method": "GET",
    "path": "/api/v1/recruitment/jobs/{id}/questions"
  },
  {
    "operationId": "createJobQuestion",
    "method": "POST",
    "path": "/api/v1/recruitment/jobs/{id}/questions"
  },
  {
    "operationId": "reorderJobQuestions",
    "method": "POST",
    "path": "/api/v1/recruitment/jobs/{id}/questions/reorder"
  },
  {
    "operationId": "deleteJobQuestion",
    "method": "DELETE",
    "path": "/api/v1/recruitment/questions/{id}"
  },
  {
    "operationId": "updateJobQuestion",
    "method": "PATCH",
    "path": "/api/v1/recruitment/questions/{id}"
  },
  {
    "operationId": "exportReport",
    "method": "POST",
    "path": "/api/v1/reports/{code}/exports"
  },
  {
    "operationId": "runReport",
    "method": "POST",
    "path": "/api/v1/reports/{code}/run"
  },
  {
    "operationId": "reportDefinitions",
    "method": "GET",
    "path": "/api/v1/reports/definitions"
  },
  {
    "operationId": "getReportExport",
    "method": "GET",
    "path": "/api/v1/reports/exports/{id}"
  },
  {
    "operationId": "getRuntimeConfig",
    "method": "GET",
    "path": "/api/v1/runtime-config"
  },
  {
    "operationId": "authPolicy",
    "method": "GET",
    "path": "/api/v1/security/auth-policy"
  },
  {
    "operationId": "createInternalUser",
    "method": "POST",
    "path": "/api/v1/security/internal-users"
  },
  {
    "operationId": "getPermissions",
    "method": "GET",
    "path": "/api/v1/security/permissions"
  },
  {
    "operationId": "getRoles",
    "method": "GET",
    "path": "/api/v1/security/roles"
  },
  {
    "operationId": "createRole",
    "method": "POST",
    "path": "/api/v1/security/roles"
  },
  {
    "operationId": "getRole",
    "method": "GET",
    "path": "/api/v1/security/roles/{id}"
  },
  {
    "operationId": "updateRole",
    "method": "PATCH",
    "path": "/api/v1/security/roles/{id}"
  },
  {
    "operationId": "activateRole",
    "method": "POST",
    "path": "/api/v1/security/roles/{id}/activate"
  },
  {
    "operationId": "deactivateRole",
    "method": "POST",
    "path": "/api/v1/security/roles/{id}/deactivate"
  },
  {
    "operationId": "assignRolePermission",
    "method": "POST",
    "path": "/api/v1/security/roles/{id}/permissions"
  },
  {
    "operationId": "removeRolePermission",
    "method": "DELETE",
    "path": "/api/v1/security/roles/{id}/permissions/{permissionId}"
  },
  {
    "operationId": "listAccessScopes",
    "method": "GET",
    "path": "/api/v1/security/scopes"
  },
  {
    "operationId": "getScope",
    "method": "GET",
    "path": "/api/v1/security/scopes/{id}"
  },
  {
    "operationId": "getUsers",
    "method": "GET",
    "path": "/api/v1/security/users"
  },
  {
    "operationId": "createUser",
    "method": "POST",
    "path": "/api/v1/security/users"
  },
  {
    "operationId": "getUser",
    "method": "GET",
    "path": "/api/v1/security/users/{id}"
  },
  {
    "operationId": "activateUser",
    "method": "POST",
    "path": "/api/v1/security/users/{id}/activate"
  },
  {
    "operationId": "listUserSessions",
    "method": "GET",
    "path": "/api/v1/security/users/{id}/sessions"
  },
  {
    "operationId": "updateUser",
    "method": "PATCH",
    "path": "/api/v1/security/users/{userId}"
  },
  {
    "operationId": "disable",
    "method": "POST",
    "path": "/api/v1/security/users/{userId}/disable"
  },
  {
    "operationId": "effectiveAccess",
    "method": "GET",
    "path": "/api/v1/security/users/{userId}/effective-access"
  },
  {
    "operationId": "assignRole",
    "method": "POST",
    "path": "/api/v1/security/users/{userId}/roles"
  },
  {
    "operationId": "removeRole",
    "method": "DELETE",
    "path": "/api/v1/security/users/{userId}/roles/{roleId}"
  },
  {
    "operationId": "assignScope",
    "method": "POST",
    "path": "/api/v1/security/users/{userId}/scopes"
  },
  {
    "operationId": "removeScope",
    "method": "DELETE",
    "path": "/api/v1/security/users/{userId}/scopes/{scopeId}"
  },
  {
    "operationId": "revokeSessions",
    "method": "POST",
    "path": "/api/v1/security/users/{userId}/sessions/revoke-all"
  },
  {
    "operationId": "getOutletKitchenPrinter",
    "method": "GET",
    "path": "/api/v1/settings/outlet-printers/{outletId}"
  },
  {
    "operationId": "saveOutletKitchenPrinter",
    "method": "PUT",
    "path": "/api/v1/settings/outlet-printers/{outletId}"
  },
  {
    "operationId": "searchTaxCodes",
    "method": "GET",
    "path": "/api/v1/tax/codes"
  },
  {
    "operationId": "createTaxCode",
    "method": "POST",
    "path": "/api/v1/tax/codes"
  },
  {
    "operationId": "updateTaxCode",
    "method": "PATCH",
    "path": "/api/v1/tax/codes/{id}"
  },
  {
    "operationId": "searchTaxInvoices",
    "method": "GET",
    "path": "/api/v1/tax/invoices"
  },
  {
    "operationId": "invoicePdf",
    "method": "GET",
    "path": "/api/v1/tax/invoices/{invoiceId}/pdf"
  },
  {
    "operationId": "invoiceXml",
    "method": "GET",
    "path": "/api/v1/tax/invoices/{invoiceId}/xml"
  },
  {
    "operationId": "searchVatReports",
    "method": "GET",
    "path": "/api/v1/vat/reports"
  },
  {
    "operationId": "getVatReport",
    "method": "GET",
    "path": "/api/v1/vat/reports/{id}"
  },
  {
    "operationId": "finalizeVatReport",
    "method": "POST",
    "path": "/api/v1/vat/reports/{id}/finalize"
  },
  {
    "operationId": "generateVatReport",
    "method": "POST",
    "path": "/api/v1/vat/reports/generate"
  },
  {
    "operationId": "getManagementWalletAccount",
    "method": "GET",
    "path": "/api/v1/wallet/accounts/{customerId}"
  },
  {
    "operationId": "adjustWalletBalance",
    "method": "POST",
    "path": "/api/v1/wallet/accounts/{customerId}/adjustments"
  },
  {
    "operationId": "recordWalletRefund",
    "method": "POST",
    "path": "/api/v1/wallet/accounts/{customerId}/refund"
  },
  {
    "operationId": "searchWasteEvents",
    "method": "GET",
    "path": "/api/v1/waste/events"
  },
  {
    "operationId": "createWasteEvent",
    "method": "POST",
    "path": "/api/v1/waste/events"
  },
  {
    "operationId": "getWasteEvent",
    "method": "GET",
    "path": "/api/v1/waste/events/{id}"
  },
  {
    "operationId": "updateWasteEvent",
    "method": "PATCH",
    "path": "/api/v1/waste/events/{id}"
  },
  {
    "operationId": "approveWasteEvent",
    "method": "POST",
    "path": "/api/v1/waste/events/{id}/approve"
  },
  {
    "operationId": "rejectWasteEvent",
    "method": "POST",
    "path": "/api/v1/waste/events/{id}/reject"
  },
  {
    "operationId": "receiveFileScanResultWebhook",
    "method": "POST",
    "path": "/api/v1/webhooks/files/scan-results"
  },
  {
    "operationId": "receivePaymentProviderWebhook",
    "method": "POST",
    "path": "/api/v1/webhooks/payments/{provider}"
  },
  {
    "operationId": "receivePlatformOrderWebhook",
    "method": "POST",
    "path": "/api/v1/webhooks/platform-orders/{provider}"
  },
  {
    "operationId": "submitZatcaInvoice",
    "method": "POST",
    "path": "/api/v1/zatca/invoices/{invoiceId}/submit"
  },
  {
    "operationId": "validateZatcaInvoice",
    "method": "POST",
    "path": "/api/v1/zatca/invoices/{invoiceId}/validate"
  },
  {
    "operationId": "searchZatcaProfiles",
    "method": "GET",
    "path": "/api/v1/zatca/profiles"
  },
  {
    "operationId": "updateZatcaProfile",
    "method": "PATCH",
    "path": "/api/v1/zatca/profiles/{id}"
  },
  {
    "operationId": "getZatcaSubmission",
    "method": "GET",
    "path": "/api/v1/zatca/submissions/{id}"
  },
  {
    "operationId": "retryZatcaSubmission",
    "method": "POST",
    "path": "/api/v1/zatca/submissions/{id}/retry"
  }
] as const;

export type GeneratedOperation = (typeof generatedOperations)[number];
