package com.ikal.ops.hr;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import com.ikal.ops.security.UserPermissionQueryService;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

@Tag("unit")
class StrictHRPermissionsTest {
    @Test
    void ordinaryReadAndManagePermissionsNeverGrantSensitiveReadOrUpdate() {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser ordinary = new CurrentUser(UUID.randomUUID(), companyId, "ordinary-hr",
                Set.of("hr.employee.read", "hr.employee.manage"),
                Set.of(new ResolvedScope(ScopeType.LEGAL_ENTITY, legalEntityId)));
        PermissionService permissions = service();

        assertThat(permissions.hasPermission(ordinary, "hr.employee.sensitive.read",
                RequiredScope.legalEntity(legalEntityId))).isFalse();
        assertThat(permissions.hasPermission(ordinary, "hr.employee.sensitive.update",
                RequiredScope.legalEntity(legalEntityId))).isFalse();
    }

    @Test
    void strongPermissionStillRequiresExactLegalEntityOrBrandScope() {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        CurrentUser companyOnly = new CurrentUser(UUID.randomUUID(), companyId, "company-hr",
                Set.of("hr.employee.sensitive.read", "hr.employee.sensitive.update"),
                Set.of(new ResolvedScope(ScopeType.IKAL_COMPANY, companyId)));
        PermissionService permissions = service();

        assertThat(permissions.hasPermission(companyOnly, "hr.employee.sensitive.read",
                RequiredScope.legalEntity(legalEntityId))).isFalse();
        assertThat(permissions.hasPermission(companyOnly, "hr.employee.sensitive.update",
                RequiredScope.brand(UUID.randomUUID()))).isFalse();
    }

    @Test
    void readUpdateAndRequestPermissionsRemainNonInterchangeable() {
        UUID companyId = UUID.randomUUID();
        CurrentUser requestReader = new CurrentUser(UUID.randomUUID(), companyId, "reader",
                Set.of("hr.request.read"),
                Set.of(new ResolvedScope(ScopeType.IKAL_COMPANY, companyId)));
        PermissionService permissions = service();

        assertThat(permissions.hasPermission(requestReader, "hr.request.read",
                RequiredScope.ikalCompany(companyId))).isTrue();
        assertThat(permissions.hasPermission(requestReader, "hr.request.manage",
                RequiredScope.ikalCompany(companyId))).isFalse();
        assertThat(permissions.hasPermission(requestReader, "hr.employee.read",
                RequiredScope.ikalCompany(companyId))).isFalse();
    }

    @Test
    void exactSensitiveUpdatePermissionIsSeededBilingually() throws Exception {
        String sql = Files.readString(Path.of("src", "main", "resources", "db", "migration",
                "V136__seed_hr_employee_sensitive_update_permission.sql"));
        assertThat(sql).contains("'hr.employee.sensitive.update'")
                .contains("'employee_sensitive'")
                .contains("'تحديث بيانات الموظف الحساسة'")
                .contains("ON CONFLICT (code) DO UPDATE");
    }

    private static PermissionService service() {
        return new PermissionService(Mockito.mock(UserPermissionQueryService.class),
                Mockito.mock(AuditService.class));
    }
}
