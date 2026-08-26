package com.ikal.ops.organization.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.repository.LegalEntityRepository;
import com.ikal.ops.organization.domain.Department;
import com.ikal.ops.organization.domain.OrganizationalStatus;
import com.ikal.ops.organization.dto.CreateDepartmentRequest;
import com.ikal.ops.organization.repository.CostCenterRepository;
import com.ikal.ops.organization.repository.DepartmentRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserResolver;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultOrganizationServiceTest {
    @Mock private CurrentUserResolver currentUserResolver;
    @Mock private PermissionService permissionService;
    @Mock private CompanyReadService companyReadService;
    @Mock private CompanyUpdateService companyUpdateService;
    @Mock private DepartmentRepository departments;
    @Mock private CostCenterRepository costCenters;
    @Mock private LegalEntityRepository legalEntities;
    @Mock private BrandRepository brands;
    @Mock private LegalEntity legalEntity;
    @Mock private Brand brand;

    private UUID companyId;
    private DefaultOrganizationService service;

    @BeforeEach
    void setUp() {
        companyId = UUID.randomUUID();
        when(currentUserResolver.currentUser()).thenReturn(new CurrentUser(
                UUID.randomUUID(), companyId, "admin",
                Set.of("organization.department.manage"), Set.of()));
        service = new DefaultOrganizationService(
                currentUserResolver, permissionService, companyReadService, companyUpdateService,
                departments, costCenters, legalEntities, brands);
    }

    @Test
    void activateDepartmentIsIdempotentWhenAlreadyActive() {
        UUID departmentId = UUID.randomUUID();
        Department department = new Department(
                companyId, UUID.randomUUID(), UUID.randomUUID(), "ops", "Ops", "العمليات", null);
        when(departments.findAccessibleById(departmentId, companyId)).thenReturn(Optional.of(department));

        assertThat(service.activateDepartment(departmentId).status()).isEqualTo("ACTIVE");
        verify(departments, never()).save(any());
    }

    @Test
    void deactivateDepartmentTransitionsAndPersists() {
        UUID departmentId = UUID.randomUUID();
        Department department = new Department(
                companyId, UUID.randomUUID(), UUID.randomUUID(), "ops", "Ops", "العمليات", null);
        when(departments.findAccessibleById(departmentId, companyId)).thenReturn(Optional.of(department));
        when(departments.save(department)).thenReturn(department);

        assertThat(service.deactivateDepartment(departmentId).status()).isEqualTo("INACTIVE");
        assertThat(department.getStatus()).isEqualTo(OrganizationalStatus.INACTIVE);
        verify(departments).save(department);
    }

    @Test
    void createDepartmentRejectsDuplicateCode() {
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        when(legalEntities.findAccessibleById(legalEntityId)).thenReturn(Optional.of(legalEntity));
        when(legalEntity.getIkalCompanyId()).thenReturn(companyId);
        when(brands.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(brand.getIkalCompanyId()).thenReturn(companyId);
        when(brand.getLegalEntityId()).thenReturn(null);
        when(departments.existsByCompanyAndCode(companyId, "ops", null)).thenReturn(true);

        assertThatThrownBy(() -> service.createDepartment(new CreateDepartmentRequest(
                        companyId, legalEntityId, brandId, null, "OPS", "Ops", "العمليات")))
                .isInstanceOf(BusinessRuleException.class);
        verify(departments, never()).save(any());
    }

    @Test
    void createDepartmentRejectsCallerOutsideCompany() {
        assertThatThrownBy(() -> service.createDepartment(new CreateDepartmentRequest(
                        UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), null, "ops", "Ops", "العمليات")))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(departments, never()).save(any());
    }

    @Test
    void rejectsDepartmentLookupWhenManagePermissionIsMissing() {
        UUID departmentId = UUID.randomUUID();
        CurrentUser actor = currentUserResolver.currentUser();
        org.mockito.Mockito.doThrow(new org.springframework.security.access.AccessDeniedException("denied"))
                .when(permissionService)
                .require(eq(actor), eq("organization.department.manage"),
                        eq(RequiredScope.ikalCompany(companyId)));

        assertThatThrownBy(() -> service.activateDepartment(departmentId))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        verify(departments, never()).findAccessibleById(any(), any());
    }
}
