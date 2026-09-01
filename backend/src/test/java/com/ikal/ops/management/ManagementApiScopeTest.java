package com.ikal.ops.management;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("integration")
class ManagementApiScopeTest {
    private static final Path ROOT = Path.of("src", "main", "java", "com", "ikal", "ops");

    @Test
    void companyScopedManagementCatalogsAlwaysUseAuthenticatedTenant() throws Exception {
        assertSource("legalentity/service/DefaultLegalEntityService.java",
                "query.ikalCompanyId()", "RequiredScope.ikalCompany");
        assertSource("customer/service/DefaultCustomerManagementSearchService.java",
                "user.ikalCompanyId()", "permissionPolicy.requireRead(user)");
        assertSource("customer/service/DefaultCustomerManagementDetailService.java",
                "user.ikalCompanyId()", "permissionPolicy.requireRead(user)");
        assertSource("content/service/DefaultContentManagementService.java",
                "RequiredScope.ikalCompany(actor.ikalCompanyId())");
        assertSource("recruitment/service/JobPostManagementService.java",
                "RequiredScope.ikalCompany(user.ikalCompanyId())",
                "findByIdAndIkalCompanyIdAndDeletedAtIsNull");
        assertSource("hr/service/EmployeeSearchService.java",
                "RequiredScope.ikalCompany(user.ikalCompanyId())",
                "Page<Employee> page = employees.searchAccessible(", "user.ikalCompanyId(),");
        assertSource("security/service/AccessScopeService.java",
                "RequiredScope.ikalCompany(user.ikalCompanyId())",
                "searchAccessible(user.ikalCompanyId(), normalized)");
        assertSource("audit/service/AuditQueryService.java",
                "RequiredScope.ikalCompany(requestedCompanyId)",
                "user.ikalCompanyId()");
    }

    @Test
    void operationalManagementServicesUseResourceSpecificScopes() throws Exception {
        assertSource("brand/service/DefaultBrandService.java", "RequiredScope.ikalCompany",
                "RequiredScope.brand");
        assertSource("outlet/service/DefaultOutletService.java", "RequiredScope.brand",
                "RequiredScope.outlet");
        assertSource("kitchen/service/DefaultKitchenService.java", "RequiredScope.kitchen");
        assertSource("menu/service/DefaultMenuManagementService.java", "RequiredScope.brand");
        assertSource("menu/service/DefaultMenuItemManagementService.java", "ScopeType.BRAND");
        assertSource("order/service/DefaultManagementOrderDetailService.java",
                "RequiredScope.ikalCompany", "RequiredScope.brand",
                "RequiredScope.outlet", "RequiredScope.kitchen");
        assertSource("complaint/service/DefaultManagementComplaintDetailService.java",
                "RequiredScope.ikalCompany", "RequiredScope.brand");
    }

    @Test
    void sensitiveEmployeeOperationsRequireLegalEntityOrBrandScope() throws Exception {
        assertSource("hr/service/EmployeeDetailService.java",
                "RequiredScope.legalEntity(employee.getLegalEntityId())",
                "RequiredScope.brand(employee.getBrandId())",
                "permissions.hasPermission(user, SENSITIVE_READ_PERMISSION, scope)");
        assertSource("hr/service/EmployeeUpdateService.java",
                "RequiredScope.legalEntity(legalEntityId)",
                "RequiredScope.brand(brandId)",
                "hr.employee.sensitive.update");
        assertSource("hr/service/EmployeeDocumentMetadataService.java",
                "RequiredScope.legalEntity(employee.getLegalEntityId())",
                "RequiredScope.brand(employee.getBrandId())");
    }

    @Test
    void repositoryAccessPathsBindIdentifiersToTenantOrResourceOwnership() throws Exception {
        assertSource("brand/repository/BrandRepository.java", "ikalCompanyId", "deletedAt");
        assertSource("outlet/repository/OutletRepository.java", "ikalCompanyId", "deletedAt");
        assertSource("kitchen/repository/KitchenRepository.java", "ikalCompanyId", "deletedAt");
        assertSource("order/repository/OrderRepository.java", "ikalCompanyId", "deletedAt");
        assertSource("customer/repository/CustomerRepository.java", "ikalCompanyId", "deletedAt");
        assertSource("recruitment/repository/JobApplicationRepository.java",
                "findByIdAndIkalCompanyIdAndDeletedAtIsNull");
        assertSource("hr/repository/EmployeeRepository.java",
                "findByIdAndIkalCompanyIdAndDeletedAtIsNull");
        assertSource("security/repository/AccessScopeRepository.java",
                "scope.ikalCompanyId = :ikalCompanyId", "scope.deletedAt is null");
    }

    @Test
    void requiredScopeRejectsAnotherTenantAndUnassignedResourceScopes() {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(UUID.randomUUID(), companyId, "manager", Set.of(),
                Set.of(
                        new ResolvedScope(ScopeType.IKAL_COMPANY, companyId),
                        new ResolvedScope(ScopeType.BRAND, brandId)));

        assertThat(RequiredScope.ikalCompany(companyId).isSatisfiedBy(user)).isTrue();
        assertThat(RequiredScope.brand(brandId).isSatisfiedBy(user)).isTrue();
        assertThat(RequiredScope.ikalCompany(UUID.randomUUID()).isSatisfiedBy(user)).isFalse();
        assertThat(RequiredScope.brand(UUID.randomUUID()).isSatisfiedBy(user)).isFalse();
        assertThat(RequiredScope.outlet(UUID.randomUUID()).isSatisfiedBy(user)).isFalse();
        assertThat(RequiredScope.kitchen(UUID.randomUUID()).isSatisfiedBy(user)).isFalse();
    }

    private static void assertSource(String relativePath, String... required) throws Exception {
        assertThat(Files.readString(ROOT.resolve(relativePath)))
                .as(relativePath)
                .contains(required);
    }
}
