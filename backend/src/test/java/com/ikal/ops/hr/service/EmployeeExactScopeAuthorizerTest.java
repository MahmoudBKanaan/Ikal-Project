package com.ikal.ops.hr.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.hr.domain.Employee;
import com.ikal.ops.hr.repository.EmployeeRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EmployeeExactScopeAuthorizerTest {
    @Mock private EmployeeRepository employees;
    @Mock private PermissionService permissions;

    @Test
    void acceptsAnyRequestedPermissionAtTheEmployeesExactScope() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        Employee employee = employee(companyId, brandId);
        CurrentUser actor = actor(companyId);
        when(employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                        employee.getId(), companyId))
                .thenReturn(Optional.of(employee));
        when(permissions.hasPermission(
                        actor, "payroll.manage", RequiredScope.brand(brandId)))
                .thenReturn(false);
        when(permissions.hasPermission(
                        actor, "payroll.salary_profile.read", RequiredScope.brand(brandId)))
                .thenReturn(true);

        assertThat(authorizer().require(
                        employee.getId(), actor,
                        "payroll.manage", "payroll.salary_profile.read"))
                .isSameAs(employee);
    }

    @Test
    void concealsAnEmployeeWhenOnlyAnotherScopeIsAuthorized() throws Exception {
        UUID companyId = UUID.randomUUID();
        Employee employee = employee(companyId, UUID.randomUUID());
        CurrentUser actor = actor(companyId);
        when(employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                        employee.getId(), companyId))
                .thenReturn(Optional.of(employee));

        assertThatThrownBy(() -> authorizer().require(
                        employee.getId(), actor, "attendance.log.read"))
                .isInstanceOf(NotFoundOrAccessDeniedException.class)
                .hasMessage("employee.not_found_or_access_denied");
    }

    private EmployeeExactScopeAuthorizer authorizer() {
        return new EmployeeExactScopeAuthorizer(employees, permissions);
    }

    private static Employee employee(UUID companyId, UUID brandId) throws Exception {
        Employee employee = new Employee(
                companyId, null, brandId, "EMP-001", "Employee", "موظف",
                "+966501234567", "employee@example.com", LocalDate.of(2024, 1, 1));
        Field id = BaseEntity.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(employee, UUID.randomUUID());
        return employee;
    }

    private static CurrentUser actor(UUID companyId) {
        return new CurrentUser(UUID.randomUUID(), companyId, "reader", Set.of(), Set.of());
    }
}
