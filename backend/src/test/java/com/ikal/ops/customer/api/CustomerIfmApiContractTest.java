package com.ikal.ops.customer.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.customer.dto.CustomerSummary;
import com.ikal.ops.customer.dto.ManagementCustomerAddressResponse;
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
    assertGetRoute(CustomerManagementController.class, "searchCustomers", "", "customer.read");
    assertGetRoute(CustomerManagementController.class, "get", "/{id}", "customer.read");

    assertThat(
            CustomerManagementAddressController.class.getAnnotation(RequestMapping.class).value())
        .containsExactly("/api/v1/customers");
    assertGetRoute(
        CustomerManagementAddressController.class, "list", "/{id}/addresses", "customer.read");

    assertThat(CustomerExportController.class.getAnnotation(RequestMapping.class).value())
        .containsExactly("/api/v1/customers/exports");
    assertPostRoute(CustomerExportController.class, "createCustomerExport", "", "customer.export");
    assertGetRoute(CustomerExportController.class, "getCustomerExport", "/{id}", "customer.export");
    assertPostRoute(
        CustomerExportController.class,
        "downloadCustomerExport",
        "/{id}/download",
        "customer.export");

    assertThat(
            CustomerManagementPrivacyRequestController.class
                .getAnnotation(RequestMapping.class)
                .value())
        .containsExactly("/api/v1/customers");
    assertGetRoute(
        CustomerManagementPrivacyRequestController.class,
        "list",
        "/{id}/privacy-requests",
        "customer.privacy.manage");
    assertGetRoute(
        CustomerManagementPrivacyRequestController.class,
        "get",
        "/{id}/privacy-requests/{requestId}",
        "customer.privacy.manage");
    assertPostRoute(
        CustomerManagementPrivacyRequestController.class,
        "resolve",
        "/{id}/privacy-requests/{requestId}/resolve",
        "customer.privacy.manage");
  }

  @Test
  void customerSearchIsPaginatedAndProvidesIfmListFields() {
    assertThat(componentNames(CustomerSummary.class))
        .containsExactly("id", "fullName", "maskedPhone", "maskedEmail", "status", "createdAt");
    assertThat(componentNames(PageResponse.class))
        .contains(
            "content", "page", "size", "totalElements", "totalPages", "hasNext", "hasPrevious");
  }

  @Test
  void customerAddressesProvideOperationalFieldsWithoutBypassingPiiPolicy() {
    assertThat(componentNames(ManagementCustomerAddressResponse.class))
        .containsExactly(
            "id",
            "label",
            "cityId",
            "neighborhoodId",
            "canonicalCityNameAr",
            "canonicalCityNameEn",
            "canonicalNeighborhoodNameAr",
            "canonicalNeighborhoodNameEn",
            "city",
            "district",
            "locationResolutionStatus",
            "addressLine",
            "latitude",
            "longitude",
            "defaultAddress");
  }

  @Test
  void ifmCustomerOperationsEnforceTenantScopePiiMaskingAndExportAudit() throws Exception {
    String controller = source("customer/api/CustomerManagementController.java");
    String search = source("customer/service/DefaultCustomerManagementSearchService.java");
    String detail = source("customer/service/DefaultCustomerManagementDetailService.java");
    String addresses = source("customer/service/DefaultCustomerManagementAddressService.java");
    String policy = source("security/policy/CustomerManagementPermissionPolicy.java");
    String summary = source("customer/dto/CustomerSummary.java");
    String addressResponse = source("customer/dto/ManagementCustomerAddressResponse.java");
    String export = source("customer/service/DefaultCustomerExportService.java");

    assertThat(controller).contains("PaginationRequest.of", "CustomerStatus", "query");
    assertThat(search)
        .contains(
            "permissionPolicy.requireRead(user)",
            "user.ikalCompanyId()",
            "CustomerSummary::from",
            "SortAllowlist");
    assertThat(detail)
        .contains(
            "permissionPolicy.requireRead(user)",
            "candidate.getIkalCompanyId().equals(user.ikalCompanyId())",
            "permissionPolicy.canReadSensitive(user)");
    assertThat(addresses)
        .contains(
            "permissionPolicy.requireRead(user)",
            "candidate.getIkalCompanyId().equals(user.ikalCompanyId())",
            "permissionPolicy.canReadSensitive(user)");
    assertThat(policy)
        .contains("customer.sensitive.read", "RequiredScope.ikalCompany(user.ikalCompanyId())");
    assertThat(summary).contains("CustomerPhoneMasker.mask", "CustomerEmailMasker.mask");
    assertThat(addressResponse).contains("includeSensitive ?", "MASKED");
    assertThat(export)
        .contains("permissionPolicy.requireExport(user)", "user.ikalCompanyId()", "audit");
  }

  private static String[] componentNames(Class<?> type) {
    return Arrays.stream(type.getRecordComponents())
        .map(component -> component.getName())
        .toArray(String[]::new);
  }

  private static void assertGetRoute(
      Class<?> controller, String methodName, String path, String permission) {
    Method method =
        Arrays.stream(controller.getDeclaredMethods())
            .filter(candidate -> candidate.getName().equals(methodName))
            .findFirst()
            .orElseThrow();
    String[] paths = method.getAnnotation(GetMapping.class).value();
    if (path.isEmpty()) {
      assertThat(paths).isEmpty();
    } else {
      assertThat(paths).containsExactly(path);
    }
    assertThat(method.getAnnotation(PreAuthorize.class).value())
        .isEqualTo("hasAuthority('" + permission + "')");
  }

  private static void assertPostRoute(
      Class<?> controller, String methodName, String path, String permission) {
    Method method =
        Arrays.stream(controller.getDeclaredMethods())
            .filter(v -> v.getName().equals(methodName))
            .findFirst()
            .orElseThrow();
    String[] paths =
        method.getAnnotation(org.springframework.web.bind.annotation.PostMapping.class).value();
    if (path.isEmpty()) assertThat(paths).isEmpty();
    else assertThat(paths).containsExactly(path);
    assertThat(method.getAnnotation(PreAuthorize.class).value())
        .isEqualTo("hasAuthority('" + permission + "')");
  }

  private static String source(String relativePath) throws Exception {
    return Files.readString(
        Path.of("src", "main", "java", "com", "ikal", "ops").resolve(relativePath));
  }
}
