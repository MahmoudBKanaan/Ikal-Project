package com.ikal.ops.hr.service;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.hr.domain.Employee;
import com.ikal.ops.hr.dto.EmployeeResponse;
import com.ikal.ops.hr.repository.EmployeeRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Strongly scoped and audited access boundary for employee contact PII. */
@Service
public class EmployeeDetailService {
    public static final String SENSITIVE_READ_PERMISSION = "hr.employee.sensitive.read";
    private final EmployeeRepository employees;
    private final PermissionService permissions;
    private final AuditService audit;

    public EmployeeDetailService(EmployeeRepository employees, PermissionService permissions,
            AuditService audit) {
        this.employees = Objects.requireNonNull(employees, "employees is required");
        this.permissions = Objects.requireNonNull(permissions, "permissions is required");
        this.audit = Objects.requireNonNull(audit, "audit is required");
    }

    @Transactional
    public EmployeeResponse get(UUID id, CurrentUser actor) {
        Objects.requireNonNull(id, "employee id is required");
        CurrentUser user = Objects.requireNonNull(actor, "actor is required");
        Employee employee = employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                        id, user.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("employee"));
        RequiredScope authorizedScope = requireSensitiveRead(employee, user);
        audit.recordEmployeeSensitiveDataRead(employee.getIkalCompanyId(), user.userId(),
                employee.getId(), authorizedScope);
        return new EmployeeResponse(employee.getId(), employee.getLegalEntityId(),
                employee.getBrandId(), employee.getEmployeeNumber(), employee.getFullNameEn(),
                employee.getFullNameAr(), employee.getPhone(), employee.getEmail(),
                employee.getHireDate(), employee.getStatus());
    }

    private RequiredScope requireSensitiveRead(Employee employee, CurrentUser user) {
        List<RequiredScope> candidates = new java.util.ArrayList<>(2);
        if (employee.getLegalEntityId() != null) {
            candidates.add(RequiredScope.legalEntity(employee.getLegalEntityId()));
        }
        if (employee.getBrandId() != null) {
            candidates.add(RequiredScope.brand(employee.getBrandId()));
        }
        RequiredScope granted = candidates.stream()
                .filter(scope -> permissions.hasPermission(user, SENSITIVE_READ_PERMISSION, scope))
                .findFirst()
                .orElse(null);
        if (granted != null) return granted;
        if (!candidates.isEmpty()) {
            permissions.require(user, SENSITIVE_READ_PERMISSION, candidates.getFirst());
        }
        throw new AccessDeniedException(
                "employee sensitive details require legal-entity or brand scope");
    }
}
