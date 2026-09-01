package com.ikal.ops.management;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

@Tag("integration")
class ManagementApiPermissionTest {

    @Test
    void organizationMenuOrderComplaintAndCustomerOperationsUseLeastPrivilege() {
        assertPermissions(Map.ofEntries(
                endpoint("legalentity.api.LegalEntityController", "searchLegalEntities", "legal_entity.read"),
                endpoint("legalentity.api.LegalEntityController", "createLegalEntity", "legal_entity.manage"),
                endpoint("brand.api.BrandController", "searchBrands", "brand.read"),
                endpoint("brand.api.BrandController", "updateBrand", "brand.manage"),
                endpoint("outlet.api.OutletController", "searchOutlets", "outlet.read"),
                endpoint("outlet.api.OutletController", "createOutlet", "outlet.manage"),
                endpoint("kitchen.api.KitchenController", "searchKitchens", "kitchen.read"),
                endpoint("kitchen.api.KitchenController", "activateKitchen", "kitchen.manage"),
                endpoint("menu.api.MenuManagementController", "searchMenus", "menu.read"),
                endpoint("menu.api.MenuItemAdminController", "updateItem", "menu.manage"),
                endpoint("order.api.OrderSearchController", "search", "orders.order.read"),
                endpoint("order.api.OrderManagementController", "getOrder", "orders.order.read"),
                endpoint("complaint.api.ManagementComplaintController", "search", "complaint.read"),
                endpoint("complaint.api.ManagementComplaintController", "reply", "complaint.manage"),
                endpoint("customer.api.CustomerManagementController", "searchCustomers", "customer.read"),
                endpoint("customer.api.CustomerManagementController", "get", "customer.read"),
                endpoint("customer.api.CustomerExportController", "createCustomerExport", "customer.export"),
                endpoint("customer.api.CustomerManagementPrivacyRequestController", "list",
                        "customer.privacy.manage"),
                endpoint("customer.api.CustomerManagementPrivacyRequestController", "get",
                        "customer.privacy.manage"),
                endpoint("customer.api.CustomerManagementPrivacyRequestController", "resolve",
                        "customer.privacy.manage")));
    }

    @Test
    void contentRecruitmentAndHrOperationsUseWorkflowSpecificPermissions() {
        assertPermissions(Map.ofEntries(
                endpoint("content.api.ContentManagementController", "createContentPage", "content.manage"),
                endpoint("content.api.ContentManagementController", "publishContentPage", "content.publish"),
                endpoint("recruitment.api.RecruitmentJobManagementController", "listRecruitmentJobs", "recruitment.job.manage"),
                endpoint("recruitment.api.RecruitmentApplicationManagementController", "search",
                        "recruitment.application.read"),
                endpoint("recruitment.api.RecruitmentApplicationDetailController", "getRecruitmentApplication",
                        "recruitment.application.read"),
                endpoint("recruitment.api.RecruitmentApplicationStatusController", "changeRecruitmentApplicationStatus",
                        "recruitment.application.manage"),
                endpoint("hr.api.EmployeeManagementController", "searchEmployees", "hr.employee.read"),
                endpoint("hr.api.EmployeeCreationController", "createEmployee", "hr.employee.manage"),
                endpoint("hr.api.EmployeeDetailController", "getEmployee", "hr.employee.sensitive.read"),
                endpoint("hr.api.EmployeeUpdateController", "updateEmployee", "hr.employee.sensitive.update"),
                endpoint("hr.api.HRRequestManagementController", "searchHRRequests", "hr.request.read"),
                endpoint("hr.api.HRRequestApprovalController", "approveHRRequest", "hr.request.manage"),
                endpoint("hr.api.HRRequestRejectionController", "rejectHRRequest", "hr.request.manage")));
    }

    @Test
    void securityAdministrationSeparatesCatalogReadAssignmentAndMutationPermissions() {
        assertPermissions(Map.ofEntries(
                endpoint("security.api.SecurityController", "getUsers", "security.user.read"),
                endpoint("security.api.SecurityController", "getUser", "security.user.read"),
                endpoint("security.api.SecurityController", "createUser", "security.user.manage"),
                endpoint("security.api.SecurityController", "activateUser", "security.user.manage"),
                endpoint("security.api.SecurityController", "listUserSessions", "security.user.manage"),
                endpoint("security.api.SecurityController", "assignRole", "security.user.manage"),
                endpoint("security.api.SecurityController", "assignScope", "security.scope.manage"),
                endpoint("security.api.SecurityController", "getRoles", "security.role.read"),
                endpoint("security.api.SecurityController", "createRole", "security.role.manage"),
                endpoint("security.api.SecurityController", "activateRole", "security.role.manage"),
                endpoint("security.api.SecurityController", "deactivateRole", "security.role.manage"),
                endpoint("security.api.SecurityController", "getPermissions", "security.permission.read"),
                endpoint("security.api.AccessScopeController", "list", "security.scope.read"),
                endpoint("security.api.AccessScopeController", "getScope", "security.scope.read"),
                endpoint("security.api.AccountStatusController", "disable", "security.user.manage")));
    }

    @Test
    void auditViewerSeparatesAuditSecurityAndResolutionPermissions() {
        assertPermissions(Map.ofEntries(
                endpoint("audit.api.AuditController", "searchAuditEvents", "audit.read"),
                endpoint("audit.api.AuditController", "getAuditEvent", "audit.read"),
                endpoint("audit.api.AuditController", "searchSecurityEvents", "audit.security.read"),
                endpoint("audit.api.AuditController", "listSecurityEvents", "audit.security.read"),
                endpoint("audit.api.AuditController", "resolveSecurityEvent",
                        "audit.security_event.resolve")));
    }

    @Test
    void operationalActionsAndSensitiveSupportingApisUseDedicatedPermissions() {
        assertPermissions(Map.ofEntries(
                endpoint("order.api.OrderAcceptanceController", "accept",
                        "orders.order.accept"),
                endpoint("order.api.OrderKitchenDispatchController", "sendToKitchen",
                        "orders.order.manage"),
                endpoint("order.api.OrderReadyController", "markReady",
                        "orders.order.manage"),
                endpoint("order.api.OrderCompletionController", "complete",
                        "orders.order.complete"),
                endpoint("order.api.OrderCancellationController", "cancel",
                        "orders.order.cancel"),
                endpoint("notification.api.NotificationTemplateManagementController", "searchNotificationTemplates",
                        "notification.template.manage"),
                endpoint("notification.api.NotificationTemplateManagementController", "createNotificationTemplate",
                        "notification.template.manage"),
                endpoint("notification.api.NotificationTemplateManagementController", "updateNotificationTemplate",
                        "notification.template.manage"),
                endpoint("file.api.FileController", "createFileUploadRequest", "file.manage"),
                endpoint("file.api.FileController", "completeFileUploadRequest", "file.manage"),
                endpoint("content.api.ContactMessageManagementController", "searchContactMessages",
                        "content.contact_message.read"),
                endpoint("customer.api.CustomerManagementAddressController", "list",
                        "customer.read"),
                endpoint("legalentity.api.LegalEntityController", "getLegalEntity",
                        "legal_entity.read"),
                endpoint("brand.api.BrandController", "getBrand", "brand.read"),
                endpoint("product.api.ProductController", "listProducts", "product.read"),
                endpoint("product.api.ProductController", "getProduct", "product.read"),
                endpoint("product.api.ProductController", "listAllergens", "product.read"),
                endpoint("product.api.ProductController", "createProduct", "product.manage"),
                endpoint("organization.api.OrganizationController", "getDepartments",
                        "organization.department.read"),
                endpoint("organization.api.OrganizationController", "getDepartment",
                        "organization.department.read"),
                endpoint("organization.api.OrganizationController", "activateDepartment",
                        "organization.department.manage"),
                endpoint("organization.api.OrganizationController", "getCostCentres",
                        "accounting.cost_center.read"),
                endpoint("organization.api.OrganizationController", "activateCostCentre",
                        "accounting.cost_center.manage")));
    }

    @Test
    void managementPermissionsNeverUseAuthenticationOnlyOrCompoundShortcuts() {
        allExpectedPermissions().forEach((key, permission) -> {
            PreAuthorize boundary = method(key).getAnnotation(PreAuthorize.class);
            assertThat(boundary.value())
                    .doesNotContain("isAuthenticated", "permitAll", "hasAnyAuthority", " or ", " and ")
                    .isEqualTo("hasAuthority('" + permission + "')");
        });
    }

    private static void assertPermissions(Map<String, String> expected) {
        expected.forEach((key, permission) -> assertThat(
                method(key).getAnnotation(PreAuthorize.class).value())
                .as(key)
                .isEqualTo("hasAuthority('" + permission + "')"));
    }

    private static Map<String, String> allExpectedPermissions() {
        return Map.ofEntries(
                endpoint("hr.api.EmployeeDetailController", "getEmployee", "hr.employee.sensitive.read"),
                endpoint("hr.api.EmployeeUpdateController", "updateEmployee", "hr.employee.sensitive.update"),
                endpoint("security.api.SecurityController", "assignRole", "security.user.manage"),
                endpoint("security.api.SecurityController", "assignScope", "security.scope.manage"),
                endpoint("security.api.AccessScopeController", "list", "security.scope.read"),
                endpoint("audit.api.AuditController", "searchAuditEvents", "audit.read"),
                endpoint("audit.api.AuditController", "listSecurityEvents", "audit.security.read"),
                endpoint("audit.api.AuditController", "resolveSecurityEvent",
                        "audit.security_event.resolve"));
    }

    private static Map.Entry<String, String> endpoint(
            String relativeClassName, String methodName, String permission) {
        return Map.entry("com.ikal.ops." + relativeClassName + "#" + methodName, permission);
    }

    private static Method method(String key) {
        int separator = key.indexOf('#');
        String className = key.substring(0, separator);
        String methodName = key.substring(separator + 1);
        try {
            return Arrays.stream(Class.forName(className).getDeclaredMethods())
                    .filter(candidate -> candidate.getName().equals(methodName))
                    .findFirst().orElseThrow();
        } catch (ClassNotFoundException exception) {
            throw new IllegalStateException("Missing management controller " + className, exception);
        }
    }
}
