package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;

class SystemAdminRestrictedRoleSeedTest {

    private static final Path MIGRATIONS = Path.of("src/main/resources/db/migration");
    private static final List<String> SYSTEM_ADMIN_ROLE_SEEDS = List.of(
            "V15__seed_security_default_roles.sql",
            "V17__seed_security_system_admin_role.sql",
            "V44__seed_security_default_system_admin_role.sql");
    private static final List<String> FORBIDDEN_PERMISSION_FRAGMENTS = List.of(
            "'accounting.",
            "'payroll.",
            "'hr.employee.sensitive",
            "'legal_entity.",
            "'orders.refund.approve'",
            "'complaint.compensation.approve'",
            "'purchasing.purchase_order.approve'",
            "'purchasing.goods_receipt.approve'",
            "'vat.report.approve'");

    @Test
    void everySystemAdminSeedUsesRestrictedTechnicalPermissions() throws IOException {
        for (String filename : SYSTEM_ADMIN_ROLE_SEEDS) {
            String sql = executableSql(MIGRATIONS.resolve(filename)).toLowerCase(Locale.ROOT);

            assertThat(sql).contains("'system.admin'");
            for (String forbidden : FORBIDDEN_PERMISSION_FRAGMENTS) {
                assertThat(sql)
                        .as("System Admin seed %s must not grant %s", filename, forbidden)
                        .doesNotContain(forbidden);
            }
        }
    }

    @Test
    void finalSystemAdminReconciliationUsesAllowlistNotBroadDomainGrant() throws IOException {
        String sql = executableSql(MIGRATIONS.resolve("V44__seed_security_default_system_admin_role.sql"));

        assertThat(sql)
                .contains("permission.code IN (")
                .contains("'security.user.manage'")
                .contains("'config.manage'")
                .contains("'audit.security_event.read'")
                .doesNotContain("permission.domain NOT IN")
                .doesNotContain("permission.action IN")
                .doesNotContain("INSERT INTO user_roles")
                .doesNotContain("INSERT INTO user_access_scopes");
    }

    private static String executableSql(Path migration) throws IOException {
        String sql = Files.readString(migration, StandardCharsets.UTF_8);
        sql = sql.replaceAll("(?s)/\\*.*?\\*/", " ");
        return sql.replaceAll("(?m)--.*$", " ");
    }
}
