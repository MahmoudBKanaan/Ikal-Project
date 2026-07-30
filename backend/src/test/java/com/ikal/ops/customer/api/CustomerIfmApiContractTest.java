package com.ikal.ops.customer.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.customer.dto.ManagementCustomerAddressResponse;
import com.ikal.ops.customer.dto.ManagementCustomerSummary;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag("architecture")
class CustomerIfmApiContractTest {

    @Test
    void exposesSkbIfmCustomerRouteSurface() {
        assertThat(CustomerManagementController.class.getAnnotation(RequestMapping.class).value())
                .containsExactly("/api/v1/customers");
        assertGetRoute(CustomerManagementController.class, "search", "", "customer.read");

        assertThat(CustomerManagementAddressController.class
                .getAnnotation(RequestMapping.class).value())
                .containsExactly("/api/v1/customers");
        assertGetRoute(CustomerManagementAddressController.class, "list",
                "/{id}/addresses", "customer.read");

        assertThat(CustomerExportController.class.getAnnotation(RequestMapping.class).value())
                .containsExactly("/api/v1/customers/export");
        assertGetRoute(CustomerExportController.class, "export", "", "crm.customer.export");
    }

    @Test
    void customerSearchIsPaginatedAndProvidesIfmListFields() {
        assertThat(componentNames(ManagementCustomerSummary.class))
                .containsExactly("id", "fullName", "phone", "email", "status", "createdAt");
        assertThat(componentNames(PageResponse.class))
                .contains("content", "page", "size", "totalElements", "totalPages",
                        "hasNext", "hasPrevious");
    }

    @Test
    void customerAddressesProvideOperationalFieldsWithoutBypassingPiiPolicy() {
        assertThat(componentNames(ManagementCustomerAddressResponse.class))
                .containsExactly("id", "label", "city", "district", "addressLine",
                        "latitude", "longitude", "defaultAddress");
    }

    @Test
    void ifmCustomerOperationsEnforceTenantScopePiiMaskingAndExportAudit() throws Exception {
        String controller = source("customer/api/CustomerManagementController.java");
        String search = source("customer/service/DefaultCustomerManagementSearchService.java");
        String addresses = source("customer/service/DefaultCustomerManagementAddressService.java");
        String policy = source("security/policy/CustomerManagementPermissionPolicy.java");
        String summary = source("customer/dto/ManagementCustomerSummary.java");
        String addressResponse = source("customer/dto/ManagementCustomerAddressResponse.java");
        String export = source("customer/service/DefaultCustomerExportService.java");

        assertThat(controller).contains("PaginationRequest.of", "CustomerStatus", "query");
        assertThat(search).contains("permissionPolicy.requireRead(user)",
                "user.ikalCompanyId()", "permissionPolicy.canReadSensitive(user)");
        assertThat(addresses).contains("permissionPolicy.requireRead(user)",
                "candidate.getIkalCompanyId().equals(user.ikalCompanyId())",
                "permissionPolicy.canReadSensitive(user)");
        assertThat(policy).contains("crm.customer.sensitive.read",
                "RequiredScope.ikalCompany(user.ikalCompanyId())");
        assertThat(summary).contains("CustomerPhoneMasker.mask");
        assertThat(addressResponse).contains("includeSensitive ?", "MASKED");
        assertThat(export).contains("permissionPolicy.requireExport(user)",
                "user.ikalCompanyId()", "audit");
    }

    private static String[] componentNames(Class<?> type) {
        return Arrays.stream(type.getRecordComponents())
                .map(component -> component.getName()).toArray(String[]::new);
    }

    private static void assertGetRoute(
            Class<?> controller, String methodName, String path, String permission) {
        Method method = Arrays.stream(controller.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals(methodName))
                .findFirst().orElseThrow();
        String[] paths = method.getAnnotation(GetMapping.class).value();
        if (path.isEmpty()) {
            assertThat(paths).isEmpty();
        } else {
            assertThat(paths).containsExactly(path);
        }
        assertThat(method.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("hasAuthority('" + permission + "')");
    }

    private static String source(String relativePath) throws Exception {
        return Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops")
                .resolve(relativePath));
    }
}
