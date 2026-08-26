package com.ikal.ops.hr.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.hr.domain.Employee;
import com.ikal.ops.hr.repository.EmployeeRepository;
import com.ikal.ops.hr.repository.OnboardingCaseRepository;
import com.ikal.ops.hr.repository.TerminationCaseRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.List;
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
class EmployeeLifecycleQueryServiceTest {
    @Mock private EmployeeRepository employees;
    @Mock private OnboardingCaseRepository onboarding;
    @Mock private TerminationCaseRepository terminations;
    @Mock private PermissionService permissions;

    @Test
    void queriesOnlyTheAuthorizedEmployeeLifecycle() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        Employee employee = employee(companyId, legalEntityId);
        CurrentUser actor = actor(companyId, legalEntityId);
        when(employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(employee.getId(), companyId))
                .thenReturn(Optional.of(employee));
        when(permissions.hasPermission(
                        actor,
                        EmployeeLifecycleQueryService.PERMISSION,
                        RequiredScope.legalEntity(legalEntityId)))
                .thenReturn(true);
        when(onboarding.findAllByIkalCompanyIdAndEmployeeIdAndDeletedAtIsNullOrderByCreatedAtDesc(
                        companyId, employee.getId()))
                .thenReturn(List.of());
        when(terminations.findAllByIkalCompanyIdAndEmployeeIdAndDeletedAtIsNullOrderByCreatedAtDesc(
                        companyId, employee.getId()))
                .thenReturn(List.of());

        var response = service().get(employee.getId(), actor);

        assertThat(response.onboarding()).isEmpty();
        assertThat(response.terminations()).isEmpty();
        verify(onboarding).findAllByIkalCompanyIdAndEmployeeIdAndDeletedAtIsNullOrderByCreatedAtDesc(
                companyId, employee.getId());
        verify(terminations).findAllByIkalCompanyIdAndEmployeeIdAndDeletedAtIsNullOrderByCreatedAtDesc(
                companyId, employee.getId());
    }

    @Test
    void concealsCrossScopeEmployeeBeforeAnyLifecycleLookup() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        Employee employee = employee(companyId, legalEntityId);
        CurrentUser actor = actor(companyId, UUID.randomUUID());
        when(employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(employee.getId(), companyId))
                .thenReturn(Optional.of(employee));

        assertThatThrownBy(() -> service().get(employee.getId(), actor))
                .isInstanceOf(NotFoundOrAccessDeniedException.class)
                .hasMessage("employee.not_found_or_access_denied");
        verify(onboarding, never())
                .findAllByIkalCompanyIdAndEmployeeIdAndDeletedAtIsNullOrderByCreatedAtDesc(
                        companyId, employee.getId());
        verify(terminations, never())
                .findAllByIkalCompanyIdAndEmployeeIdAndDeletedAtIsNullOrderByCreatedAtDesc(
                        companyId, employee.getId());
    }

    private EmployeeLifecycleQueryService service() {
        return new EmployeeLifecycleQueryService(
                employees, onboarding, terminations, permissions);
    }

    private static Employee employee(UUID companyId, UUID legalEntityId) throws Exception {
        Employee employee = new Employee(
                companyId,
                legalEntityId,
                null,
                "EMP-001",
                "Employee",
                "موظف",
                "+966501234567",
                "employee@example.com",
                LocalDate.of(2024, 1, 1));
        Field id = BaseEntity.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(employee, UUID.randomUUID());
        return employee;
    }

    private static CurrentUser actor(UUID companyId, UUID legalEntityId) {
        return new CurrentUser(
                UUID.randomUUID(),
                companyId,
                "hr-manager",
                Set.of(EmployeeLifecycleQueryService.PERMISSION),
                Set.of(new ResolvedScope(ScopeType.LEGAL_ENTITY, legalEntityId)));
    }
}
