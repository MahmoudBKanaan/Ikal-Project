package com.ikal.ops.security.policy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.security.domain.Permission;
import com.ikal.ops.security.domain.Role;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TechnicalRolePrivilegePolicyTest {

    private final Role systemAdmin = new Role(
            UUID.randomUUID(), "system.admin", "System Admin", "مدير النظام");
    private final Role operations = new Role(
            UUID.randomUUID(), "operations.manager", "Operations Manager", null);

    @Test
    void recognizesTechnicalRoleCodes() {
        assertThat(TechnicalRolePrivilegePolicy.isTechnicalRoleCode("SYSTEM.ADMIN")).isTrue();
        assertThat(TechnicalRolePrivilegePolicy.isTechnicalRoleCode("dev_super_admin")).isTrue();
        assertThat(TechnicalRolePrivilegePolicy.isTechnicalRoleCode("operations.manager")).isFalse();
    }

    @Test
    void treatsHrPayrollAndFinanceAsUnrelatedToTechnicalRoles() {
        assertThat(TechnicalRolePrivilegePolicy.isUnrelatedHrOrFinance(
                        new Permission("hr.employee.manage", "hr", "employee", "manage")))
                .isTrue();
        assertThat(TechnicalRolePrivilegePolicy.isUnrelatedHrOrFinance(
                        new Permission("payroll.run.read", "payroll", "run", "read")))
                .isTrue();
        assertThat(TechnicalRolePrivilegePolicy.isUnrelatedHrOrFinance(
                        new Permission("accounting.journal.manage", "accounting", "journal", "manage")))
                .isTrue();
        assertThat(TechnicalRolePrivilegePolicy.isUnrelatedHrOrFinance(
                        new Permission("security.user.manage", "security", "user", "manage")))
                .isFalse();
    }

    @Test
    void rejectsAssigningHrPermissionToSystemAdmin() {
        assertThatThrownBy(() -> TechnicalRolePrivilegePolicy.rejectUnrelatedHrFinance(
                        systemAdmin, new Permission("hr.employee.sensitive.read", "hr", "employee", "read")))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void allowsTechnicalPermissionsOnSystemAdminAndHrOnNonTechnicalRoles() {
        TechnicalRolePrivilegePolicy.rejectUnrelatedHrFinance(
                systemAdmin, new Permission("security.user.manage", "security", "user", "manage"));
        TechnicalRolePrivilegePolicy.rejectUnrelatedHrFinance(
                operations, new Permission("hr.employee.manage", "hr", "employee", "manage"));
    }
}
