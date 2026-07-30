package com.ikal.ops.hr.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.hr.domain.Employee;
import com.ikal.ops.hr.dto.EmployeeResponse;
import com.ikal.ops.hr.repository.EmployeeRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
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
import org.springframework.security.access.AccessDeniedException;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class EmployeeDetailServiceTest {
    @Mock private EmployeeRepository employees;
    @Mock private PermissionService permissions;
    @Mock private AuditService audit;

    @Test
    void returnsSensitiveDetailUnderLegalEntityScopeAndAuditsMetadataOnly() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        Employee employee = employee(companyId, legalEntityId, null);
        CurrentUser actor = actor(companyId,
                Set.of(new ResolvedScope(ScopeType.LEGAL_ENTITY, legalEntityId)));
        RequiredScope scope = RequiredScope.legalEntity(legalEntityId);
        when(employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(employee.getId(), companyId))
                .thenReturn(Optional.of(employee));
        when(permissions.hasPermission(actor, "hr.employee.sensitive.read", scope))
                .thenReturn(true);

        EmployeeResponse result = service().get(employee.getId(), actor);

        assertThat(result.phone()).isEqualTo("+966501234567");
        assertThat(result.email()).isEqualTo("employee@example.com");
        verify(audit).recordEmployeeSensitiveDataRead(companyId, actor.userId(),
                employee.getId(), scope);
    }

    @Test
    void brandScopeCanAuthorizeWhenLegalEntityScopeDoesNot() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        Employee employee = employee(companyId, legalEntityId, brandId);
        CurrentUser actor = actor(companyId,
                Set.of(new ResolvedScope(ScopeType.BRAND, brandId)));
        when(employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(employee.getId(), companyId))
                .thenReturn(Optional.of(employee));
        when(permissions.hasPermission(actor, "hr.employee.sensitive.read",
                RequiredScope.legalEntity(legalEntityId))).thenReturn(false);
        when(permissions.hasPermission(actor, "hr.employee.sensitive.read",
                RequiredScope.brand(brandId))).thenReturn(true);

        service().get(employee.getId(), actor);

        verify(audit).recordEmployeeSensitiveDataRead(companyId, actor.userId(), employee.getId(),
                RequiredScope.brand(brandId));
    }

    @Test
    void missingDeletedOrCrossTenantEmployeeIsNonEnumeratingAndNotAudited() {
        CurrentUser actor = actor(UUID.randomUUID(), Set.of());
        UUID id = UUID.randomUUID();
        when(employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(id, actor.ikalCompanyId()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().get(id, actor))
                .isInstanceOf(NotFoundOrAccessDeniedException.class)
                .hasMessage("employee.not_found_or_access_denied");
        verify(audit, never()).recordEmployeeSensitiveDataRead(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void deniedSensitiveScopeCreatesNoSuccessfulReadAudit() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        Employee employee = employee(companyId, legalEntityId, null);
        CurrentUser actor = actor(companyId, Set.of());
        RequiredScope scope = RequiredScope.legalEntity(legalEntityId);
        when(employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(employee.getId(), companyId))
                .thenReturn(Optional.of(employee));
        org.mockito.Mockito.doThrow(new AccessDeniedException("denied"))
                .when(permissions).require(actor, "hr.employee.sensitive.read", scope);

        assertThatThrownBy(() -> service().get(employee.getId(), actor))
                .isInstanceOf(AccessDeniedException.class);
        verify(audit, never()).recordEmployeeSensitiveDataRead(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void employeeWithoutLegalEntityOrBrandScopeFailsClosedWithoutAudit() throws Exception {
        UUID companyId = UUID.randomUUID();
        Employee employee = employee(companyId, null, null);
        CurrentUser actor = actor(companyId, Set.of());
        when(employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(employee.getId(), companyId))
                .thenReturn(Optional.of(employee));

        assertThatThrownBy(() -> service().get(employee.getId(), actor))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("employee sensitive details require legal-entity or brand scope");

        verify(permissions, never()).hasPermission(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.any());
        verify(audit, never()).recordEmployeeSensitiveDataRead(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void auditFailurePreventsSensitiveEmployeeDetailsFromBeingReturned() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        Employee employee = employee(companyId, legalEntityId, null);
        CurrentUser actor = actor(companyId,
                Set.of(new ResolvedScope(ScopeType.LEGAL_ENTITY, legalEntityId)));
        RequiredScope scope = RequiredScope.legalEntity(legalEntityId);
        when(employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(employee.getId(), companyId))
                .thenReturn(Optional.of(employee));
        when(permissions.hasPermission(actor, "hr.employee.sensitive.read", scope))
                .thenReturn(true);
        doThrow(new IllegalStateException("audit unavailable"))
                .when(audit).recordEmployeeSensitiveDataRead(
                        companyId, actor.userId(), employee.getId(), scope);

        assertThatThrownBy(() -> service().get(employee.getId(), actor))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("audit unavailable");
    }

    private EmployeeDetailService service() {
        return new EmployeeDetailService(employees, permissions, audit);
    }

    private static Employee employee(UUID companyId, UUID legalEntityId, UUID brandId)
            throws Exception {
        Employee employee = new Employee(companyId, legalEntityId, brandId, "EMP-001",
                "Employee", "موظف", "+966501234567", "employee@example.com",
                LocalDate.of(2024, 1, 1));
        Field id = BaseEntity.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(employee, UUID.randomUUID());
        return employee;
    }

    private static CurrentUser actor(UUID companyId, Set<ResolvedScope> scopes) {
        return new CurrentUser(UUID.randomUUID(), companyId, "hr-reader",
                Set.of("hr.employee.sensitive.read"), scopes);
    }
}
