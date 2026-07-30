package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;

class SeedRolePermissionsLeastPrivilegeTest {

    private static final Path MIGRATIONS = Path.of("src/main/resources/db/migration");
    private static final List<String> ROLE_PERMISSION_SEEDS = List.of(
            "V15__seed_security_default_roles.sql",
            "V16__seed_security_ceo_role.sql",
            "V17__seed_security_system_admin_role.sql",
            "V43__seed_security_default_ceo_role.sql",
            "V44__seed_security_default_system_admin_role.sql");

    @Test
    void everyRolePermissionSeedIsScopedNamedAndConflictSafe() throws IOException {
        for (String filename : ROLE_PERMISSION_SEEDS) {
            String sql = executableSql(MIGRATIONS.resolve(filename));
            String normalized = sql.toLowerCase(Locale.ROOT);

            assertThat(normalized)
                    .contains("insert into role_permissions")
                    .contains("role.ikal_company_id = '00000000-0000-0000-0000-000000000001'")
                    .contains("role.code =")
                    .contains("on conflict (role_id, permission_id) do nothing")
                    .doesNotContain("cross join")
                    .doesNotContain(" on true")
                    .doesNotContain("1 = 1")
                    .doesNotContain("permission.code like '%'")
                    .doesNotContain("insert into user_roles")
                    .doesNotContain("insert into user_access_scopes");
        }
    }

    @Test
    void finalCeoAndSystemAdminSeedsHaveSeparatedPolicies() throws IOException {
        String ceo = executableSql(MIGRATIONS.resolve("V43__seed_security_default_ceo_role.sql"));
        String systemAdmin =
                executableSql(MIGRATIONS.resolve("V44__seed_security_default_system_admin_role.sql"));

        assertThat(ceo)
                .contains("permission.domain NOT IN ('audit', 'security', 'system')")
                .doesNotContain("permission.code IN (");
        assertThat(systemAdmin)
                .contains("permission.code IN (")
                .doesNotContain("permission.domain NOT IN")
                .doesNotContain("'accounting.", "'payroll.", "'legal_entity.");
    }

    @Test
    void strategyDocumentsLeastPrivilegeSeedRules() throws IOException {
        assertThat(Files.readString(Path.of("docs/database/SEED_DATA_STRATEGY.md"), StandardCharsets.UTF_8))
                .contains("Seeded role permissions follow least privilege")
                .contains("explicit technical allowlist")
                .contains("Wildcard grants and broad cross joins are forbidden");
    }

    private static String executableSql(Path migration) throws IOException {
        String sql = Files.readString(migration, StandardCharsets.UTF_8);
        sql = sql.replaceAll("(?s)/\\*.*?\\*/", " ");
        return sql.replaceAll("(?m)--.*$", " ");
    }
}
