package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class DefaultSystemAdminRoleSeedTest {

    private static final Path SEED =
            Path.of("src/main/resources/db/migration/V44__seed_security_default_system_admin_role.sql");

    @Test
    void defaultSystemAdminUsesExplicitTechnicalAllowlistWithoutUserAssignment() throws IOException {
        String sql = Files.readString(SEED, StandardCharsets.UTF_8);

        assertThat(SEED).exists().isRegularFile();
        assertThat(sql)
                .contains("INSERT INTO roles")
                .contains("'system.admin'")
                .contains("'System Admin'")
                .contains("'مدير النظام'")
                .contains("'ACTIVE'")
                .contains("ON CONFLICT (ikal_company_id, code) DO UPDATE SET")
                .contains("INSERT INTO role_permissions")
                .contains("permission.code IN (")
                .contains("'security.user.manage'")
                .contains("'config.manage'")
                .contains("'audit.security_event.read'")
                .contains("ON CONFLICT (role_id, permission_id) DO NOTHING")
                .doesNotContain("INSERT INTO user_roles")
                .doesNotContain("INSERT INTO user_access_scopes")
                .doesNotContain("permission.domain NOT IN");
    }
}
