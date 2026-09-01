package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.ScopeType;
import com.ikal.ops.security.domain.UserType;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

class AccessAssignmentPolicyTest {

    @Test
    void companyScopeRequiresInternalManagerRoleAndPrivilegedAdministrator() {
        CurrentUser administrator = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "admin",
                Set.of("system.admin"), Set.of());

        assertThatCode(() -> AccessAssignmentPolicy.requireScopeCompatible(
                UserType.INTERNAL, ScopeType.IKAL_COMPANY, Set.of("operations_manager"), administrator))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> AccessAssignmentPolicy.requireScopeCompatible(
                UserType.EMPLOYEE, ScopeType.IKAL_COMPANY, Set.of("operations_manager"), administrator))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> AccessAssignmentPolicy.requireScopeCompatible(
                UserType.INTERNAL, ScopeType.IKAL_COMPANY, Set.of("employee"), administrator))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void customerApplicantEmployeeAndCourierCompatibilityFailsClosed() {
        assertThatThrownBy(() -> AccessAssignmentPolicy.requireRoleCompatible(UserType.CUSTOMER, "ceo"))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> AccessAssignmentPolicy.requireRoleCompatible(UserType.APPLICANT, "hr_manager"))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> AccessAssignmentPolicy.requireRoleCompatible(UserType.EMPLOYEE, "finance_manager"))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> AccessAssignmentPolicy.requireScopeCompatible(
                UserType.EMPLOYEE, ScopeType.KITCHEN, Set.of("delivery.courier"), null))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void selfScopeCanNeverBeDelegated() {
        assertThatThrownBy(() -> AccessAssignmentPolicy.requireScopeCompatible(
                UserType.INTERNAL, ScopeType.SELF, Set.of("ceo"), null))
                .isInstanceOf(AccessDeniedException.class);
    }
}
