package com.ikal.ops.platformorder.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.support.BaseIntegrationTest;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RawPayloadPermissionIT extends BaseIntegrationTest {
    @BeforeEach
    void migrateCleanDatabase() {
        Flyway flyway = Flyway.configure()
                .dataSource(postgresJdbcUrl(), postgresUsername(), postgresPassword())
                .locations("classpath:db/migration")
                .cleanDisabled(false)
                .load();
        flyway.clean();
        flyway.migrate();
    }

    @Test
    void migrationSeedsDedicatedActiveBilingualPermission() throws Exception {
        try (Connection connection = connection();
                Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery("""
                        SELECT domain, resource, action, description_en, description_ar, deleted_at
                        FROM permissions WHERE code='integration.payload.raw.read'
                        """)) {
            assertThat(result.next()).isTrue();
            assertThat(result.getString("domain")).isEqualTo("integration");
            assertThat(result.getString("resource")).isEqualTo("payload_raw");
            assertThat(result.getString("action")).isEqualTo("read");
            assertThat(result.getString("description_en")).isNotBlank();
            assertThat(result.getString("description_ar"))
                    .isEqualTo("عرض حمولات التكامل الخام المقيدة");
            assertThat(result.getTimestamp("deleted_at")).isNull();
            assertThat(result.next()).isFalse();
        }
    }

    @Test
    void permissionIsNotGrantedToAnyDefaultRoleIncludingSystemAdmin() throws Exception {
        try (Connection connection = connection();
                Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery("""
                        SELECT role.code
                        FROM role_permissions assignment
                        JOIN roles role ON role.id=assignment.role_id
                        JOIN permissions permission ON permission.id=assignment.permission_id
                        WHERE permission.code='integration.payload.raw.read'
                          AND assignment.deleted_at IS NULL
                        """)) {
            assertThat(result.next()).isFalse();
        }
    }

    private Connection connection() throws Exception {
        return DriverManager.getConnection(postgresJdbcUrl(), postgresUsername(), postgresPassword());
    }
}
