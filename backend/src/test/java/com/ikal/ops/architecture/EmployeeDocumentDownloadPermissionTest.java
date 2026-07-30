package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class EmployeeDocumentDownloadPermissionTest {
    private static final Path MIGRATION = Path.of(
            "src", "main", "resources", "db", "migration",
            "V90__seed_hr_employee_sensitive_read_permission.sql");

    @Test
    void seedsStrongHrSensitivePermissionWithoutSystemAdminGrant() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("'hr.employee.sensitive.read'")
                .contains("'hr',")
                .contains("'employee',")
                .contains("'sensitive_read',")
                .contains("role.code = 'ceo'")
                .doesNotContain("role.code = 'system.admin'");
    }
}
