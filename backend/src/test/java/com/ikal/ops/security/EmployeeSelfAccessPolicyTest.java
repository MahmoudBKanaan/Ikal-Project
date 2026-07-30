package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.ikal.ops.audit.AuditService;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class EmployeeSelfAccessPolicyTest {

    @Mock
    private UserPermissionQueryService queryService;

    @Mock
    private AuditService auditService;

    @Test
    void employeeCanReadOwnLimitedProfile() {
        UUID appUserId = UUID.randomUUID();
        CurrentUser employee = employee(appUserId, Set.of("hr.employee.read"), Set.of());
        RequiredScope scope = RequiredScope.self(appUserId);
        PermissionService service = service();

        assertThat(service.hasPermission(employee, "hr.employee.read", scope)).isTrue();
        service.require(employee, "hr.employee.read", scope);

        verify(auditService, never()).recordPermissionDenied(employee, "hr.employee.read", scope);
    }

    @Test
    void employeeCanSubmitOwnHrRequestWhenSelfServicePermissionIsEnabled() {
        UUID appUserId = UUID.randomUUID();
        CurrentUser employee = employee(appUserId, Set.of("hr.request.create"), Set.of());

        assertThat(service().hasPermission(
                        employee,
                        "hr.request.create",
                        RequiredScope.self(appUserId)))
                .isTrue();
    }

    @Test
    void employeeCannotReadAnotherEmployeesProfileAndAttemptIsAudited() {
        CurrentUser employee = employee(UUID.randomUUID(), Set.of("hr.employee.read"), Set.of());
        RequiredScope otherEmployee = RequiredScope.self(UUID.randomUUID());
        PermissionService service = service();

        assertThat(service.hasPermission(employee, "hr.employee.read", otherEmployee)).isFalse();
        assertThatThrownBy(() -> service.require(employee, "hr.employee.read", otherEmployee))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: hr.employee.read");

        verify(auditService).recordPermissionDenied(employee, "hr.employee.read", otherEmployee);
    }

    @Test
    void selfScopeDoesNotGrantSensitiveEmployeeFieldsWithoutPermission() {
        UUID appUserId = UUID.randomUUID();
        CurrentUser employee = employee(appUserId, Set.of("hr.employee.read"), Set.of());

        assertThat(service().hasPermission(
                        employee,
                        "hr.employee.sensitive",
                        RequiredScope.self(appUserId)))
                .isFalse();
    }

    @Test
    void forgedStoredSelfScopeCannotImpersonateAnotherEmployee() {
        UUID appUserId = UUID.randomUUID();
        UUID otherAppUserId = UUID.randomUUID();
        CurrentUser employee = employee(
                appUserId,
                Set.of("hr.employee.read"),
                Set.of(ResolvedScope.of(ScopeType.SELF, otherAppUserId)));

        assertThat(RequiredScope.self(appUserId).isSatisfiedBy(employee)).isTrue();
        assertThat(RequiredScope.self(otherAppUserId).isSatisfiedBy(employee)).isFalse();
    }

    @Test
    void legalEntityScopeDoesNotSatisfyEmployeeSelfScopeWithSameId() {
        UUID appUserId = UUID.randomUUID();
        CurrentUser employee = employee(
                UUID.randomUUID(),
                Set.of("hr.employee.read"),
                Set.of(ResolvedScope.of(ScopeType.LEGAL_ENTITY, appUserId)));

        assertThat(RequiredScope.self(appUserId).isSatisfiedBy(employee)).isFalse();
    }

    @Test
    void ceoAndSystemAdminRolesCannotBypassAnotherEmployeesSelfBoundary() {
        UUID otherAppUserId = UUID.randomUUID();
        CurrentUser ceo = employee(
                UUID.randomUUID(),
                Set.of("ikal.ceo", "hr.employee.read"),
                Set.of());
        CurrentUser systemAdmin = employee(
                UUID.randomUUID(),
                Set.of("system.admin", "hr.employee.read"),
                Set.of());
        RequiredScope otherEmployee = RequiredScope.self(otherAppUserId);

        assertThat(service().hasPermission(ceo, "hr.employee.read", otherEmployee)).isFalse();
        assertThat(service().hasPermission(systemAdmin, "hr.employee.read", otherEmployee)).isFalse();
    }

    private PermissionService service() {
        return new PermissionService(queryService, auditService);
    }

    private static CurrentUser employee(
            UUID appUserId,
            Set<String> permissions,
            Set<ResolvedScope> scopes) {
        return new CurrentUser(appUserId, UUID.randomUUID(), "employee-subject", permissions, scopes);
    }
}
