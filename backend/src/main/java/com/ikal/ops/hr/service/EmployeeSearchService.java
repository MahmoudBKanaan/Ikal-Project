package com.ikal.ops.hr.service;

import com.ikal.ops.common.search.ArabicSearchNormalizer;
import com.ikal.ops.hr.domain.EmployeeStatus;
import com.ikal.ops.hr.dto.EmployeeSummary;
import com.ikal.ops.hr.repository.EmployeeRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/** Tenant-safe, data-minimized employee management search. */
@Service
public class EmployeeSearchService {
    public static final String READ_PERMISSION = "hr.employee.read";
    private final EmployeeRepository employees;
    private final PermissionService permissions;

    public EmployeeSearchService(EmployeeRepository employees, PermissionService permissions) {
        this.employees = Objects.requireNonNull(employees, "employees is required");
        this.permissions = Objects.requireNonNull(permissions, "permissions is required");
    }

    @Transactional(readOnly = true)
    public List<EmployeeSummary> search(UUID legalEntityId, UUID brandId,
            EmployeeStatus status, String query, CurrentUser actor) {
        CurrentUser user = Objects.requireNonNull(actor, "actor is required");
        permissions.require(user, READ_PERMISSION,
                RequiredScope.ikalCompany(user.ikalCompanyId()));
        String normalized = StringUtils.hasText(query)
                ? ArabicSearchNormalizer.normalizeForSearch(query) : null;
        return employees.searchAccessible(user.ikalCompanyId(), legalEntityId, brandId,
                        status, normalized)
                .stream()
                .map(employee -> new EmployeeSummary(employee.getId(), employee.getLegalEntityId(),
                        employee.getBrandId(), employee.getEmployeeNumber(),
                        employee.getFullNameEn(), employee.getFullNameAr(),
                        employee.getHireDate(), employee.getStatus()))
                .toList();
    }
}
