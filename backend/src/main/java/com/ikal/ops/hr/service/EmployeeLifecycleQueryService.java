package com.ikal.ops.hr.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.hr.domain.Employee;
import com.ikal.ops.hr.dto.EmployeeLifecycleResponse;
import com.ikal.ops.hr.dto.HRWorkflowDtos.OnboardingResponse;
import com.ikal.ops.hr.dto.HRWorkflowDtos.TerminationResponse;
import com.ikal.ops.hr.repository.EmployeeRepository;
import com.ikal.ops.hr.repository.OnboardingCaseRepository;
import com.ikal.ops.hr.repository.TerminationCaseRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Exact-scope lifecycle projection for the sensitive employee detail workspace. */
@Service
public class EmployeeLifecycleQueryService {
    public static final String PERMISSION = "hr.employee.manage";

    private final EmployeeRepository employees;
    private final OnboardingCaseRepository onboarding;
    private final TerminationCaseRepository terminations;
    private final PermissionService permissionService;

    public EmployeeLifecycleQueryService(
            EmployeeRepository employees,
            OnboardingCaseRepository onboarding,
            TerminationCaseRepository terminations,
            PermissionService permissionService) {
        this.employees = Objects.requireNonNull(employees, "employees is required");
        this.onboarding = Objects.requireNonNull(onboarding, "onboarding is required");
        this.terminations = Objects.requireNonNull(terminations, "terminations is required");
        this.permissionService = Objects.requireNonNull(permissionService, "permissionService is required");
    }

    @Transactional(readOnly = true)
    public EmployeeLifecycleResponse get(UUID employeeId, CurrentUser actor) {
        CurrentUser user = Objects.requireNonNull(actor, "actor is required");
        Employee employee = employees.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                        Objects.requireNonNull(employeeId, "employeeId is required"),
                        user.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("employee"));
        requireExactScope(employee, user);
        return new EmployeeLifecycleResponse(
                onboarding
                        .findAllByIkalCompanyIdAndEmployeeIdAndDeletedAtIsNullOrderByCreatedAtDesc(
                                user.ikalCompanyId(), employee.getId())
                        .stream()
                        .map(OnboardingResponse::from)
                        .toList(),
                terminations
                        .findAllByIkalCompanyIdAndEmployeeIdAndDeletedAtIsNullOrderByCreatedAtDesc(
                                user.ikalCompanyId(), employee.getId())
                        .stream()
                        .map(TerminationResponse::from)
                        .toList());
    }

    private void requireExactScope(Employee employee, CurrentUser user) {
        List<RequiredScope> candidates = new ArrayList<>(2);
        if (employee.getLegalEntityId() != null) {
            candidates.add(RequiredScope.legalEntity(employee.getLegalEntityId()));
        }
        if (employee.getBrandId() != null) {
            candidates.add(RequiredScope.brand(employee.getBrandId()));
        }
        boolean authorized = candidates.stream()
                .anyMatch(scope -> permissionService.hasPermission(user, PERMISSION, scope));
        if (!authorized) {
            throw NotFoundOrAccessDeniedException.forResource("employee");
        }
    }
}
