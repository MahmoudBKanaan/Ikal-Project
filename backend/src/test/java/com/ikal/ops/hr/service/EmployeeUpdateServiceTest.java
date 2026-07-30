package com.ikal.ops.hr.service;

import com.ikal.ops.audit.AuditService;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.hr.domain.Employee;
import com.ikal.ops.hr.domain.EmployeeStatus;
import com.ikal.ops.hr.dto.EmployeeResponse;
import com.ikal.ops.hr.dto.UpdateEmployeeRequest;
import com.ikal.ops.hr.repository.EmployeeRepository;
import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.repository.LegalEntityRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class EmployeeUpdateServiceTest {
    @Mock private EmployeeRepository employees;
    @Mock private LegalEntityRepository legalEntities;
    @Mock private BrandRepository brands;
    @Mock private PermissionService permissions;
    @Mock private AuditService audit;

    @Test
    void updatesMutableProfileAndScopesWithoutChangingIdentityOrStatus() throws Exception {
        CurrentUser actor = actor();
        Employee employee = employee(actor.ikalCompanyId());
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        LegalEntity legalEntity = new LegalEntity(actor.ikalCompanyId(), "Ikal", "إكال", "CR-1");
        Brand brand = org.mockito.Mockito.mock(Brand.class);
        when(brand.belongsToIkalCompany(actor.ikalCompanyId())).thenReturn(true);
        when(brand.getLegalEntityId()).thenReturn(legalEntityId);
        when(employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                employee.getId(), actor.ikalCompanyId())).thenReturn(Optional.of(employee));
        when(legalEntities.findAccessibleById(legalEntityId)).thenReturn(Optional.of(legalEntity));
        when(brands.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        when(permissions.hasPermission(actor, "hr.employee.sensitive.update",
                RequiredScope.legalEntity(legalEntityId))).thenReturn(true);
        UpdateEmployeeRequest request = new UpdateEmployeeRequest(legalEntityId, brandId,
                "Updated Name", "الاسم المحدث", "+966509999999", "NEW@EXAMPLE.COM",
                LocalDate.of(2025, 1, 1));

        EmployeeResponse response = service().update(employee.getId(), request, actor);

        verify(permissions).hasPermission(actor, "hr.employee.sensitive.update",
                RequiredScope.legalEntity(legalEntityId));
        assertThat(response.employeeNumber()).isEqualTo("EMP-001");
        assertThat(response.fullNameAr()).isEqualTo("الاسم المحدث");
        assertThat(response.email()).isEqualTo("new@example.com");
        assertThat(response.status()).isEqualTo(EmployeeStatus.ACTIVE);
        verify(audit).recordEmployeeSensitiveDataUpdated(actor.ikalCompanyId(), actor.userId(),
                employee.getId(), RequiredScope.legalEntity(legalEntityId),
                Set.of("legalEntityId", "brandId", "fullNameEn", "fullNameAr", "phone",
                        "email", "hireDate"));
    }

    @Test
    void missingOrCrossTenantEmployeeUsesNonEnumeratingFailureAndDoesNotResolveScopes() {
        CurrentUser actor = actor();
        UUID id = UUID.randomUUID();
        when(employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, actor.ikalCompanyId()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().update(id, request(), actor))
                .isInstanceOf(NotFoundOrAccessDeniedException.class)
                .hasMessage("employee.not_found_or_access_denied");
        verify(legalEntities, never()).findAccessibleById(org.mockito.ArgumentMatchers.any());
        verify(brands, never()).findAccessibleById(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void invalidReplacementIsAtomic() throws Exception {
        CurrentUser actor = actor();
        Employee employee = employee(actor.ikalCompanyId());
        when(employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                employee.getId(), actor.ikalCompanyId())).thenReturn(Optional.of(employee));
        UpdateEmployeeRequest invalid = new UpdateEmployeeRequest(null, null, "Changed",
                "متغير", "bad-phone", null, LocalDate.of(2025, 1, 1));

        assertThatThrownBy(() -> service().update(employee.getId(), invalid, actor))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        assertThat(employee.getFullNameEn()).isEqualTo("Original Name");
        assertThat(employee.getPhone()).isEqualTo("+966501234567");
        verify(audit, never()).recordEmployeeSensitiveDataUpdated(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
    }

    private EmployeeUpdateService service() {
        return new EmployeeUpdateService(employees, legalEntities, brands, permissions, audit);
    }

    private static Employee employee(UUID companyId) throws Exception {
        Employee employee = new Employee(companyId, null, null, "EMP-001", "Original Name",
                "الاسم الأصلي", "+966501234567", "old@example.com", LocalDate.of(2024, 1, 1));
        Field id = BaseEntity.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(employee, UUID.randomUUID());
        return employee;
    }

    private static UpdateEmployeeRequest request() {
        return new UpdateEmployeeRequest(null, null, "Updated", "محدث", "+966509999999",
                null, LocalDate.of(2025, 1, 1));
    }

    private static CurrentUser actor() {
        return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "hr-manager",
                Set.of("hr.employee.sensitive.update"), Set.of());
    }
}
