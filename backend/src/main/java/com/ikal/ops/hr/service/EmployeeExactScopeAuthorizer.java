package com.ikal.ops.hr.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.hr.domain.Employee;
import com.ikal.ops.hr.repository.EmployeeRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Concealing exact-scope guard shared by employee-specific section queries. */
@Service
public class EmployeeExactScopeAuthorizer {
    private final EmployeeRepository employees;
    private final PermissionService permissions;

    public EmployeeExactScopeAuthorizer(
            EmployeeRepository employees, PermissionService permissions) {
        this.employees = Objects.requireNonNull(employees, "employees is required");
        this.permissions = Objects.requireNonNull(permissions, "permissions is required");
    }

    public Employee require(
            UUID employeeId, CurrentUser actor, String... acceptedPermissions) {
        CurrentUser user = Objects.requireNonNull(actor, "actor is required");
        Employee employee = employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                        Objects.requireNonNull(employeeId, "employeeId is required"),
                        user.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("employee"));
        List<RequiredScope> scopes = java.util.stream.Stream.of(
                        employee.getLegalEntityId() == null
                                ? null
                                : RequiredScope.legalEntity(employee.getLegalEntityId()),
                        employee.getBrandId() == null
                                ? null
                                : RequiredScope.brand(employee.getBrandId()))
                .filter(Objects::nonNull)
                .toList();
        boolean allowed = java.util.Arrays.stream(acceptedPermissions)
                .anyMatch(permission -> scopes.stream()
                        .anyMatch(scope -> permissions.hasPermission(user, permission, scope)));
        if (!allowed) {
            throw NotFoundOrAccessDeniedException.forResource("employee");
        }
        return employee;
    }
}
