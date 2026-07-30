package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class ActiveMvpPermissionSeedIT extends BaseIntegrationTest {

    private static final Set<String> REQUIRED_CODES = Set.of(
            "config.read", "config.manage",
            "security.user.read", "security.user.manage",
            "audit.event.read", "audit.security_event.read", "audit.security_event.resolve",
            "organization.company.read", "organization.company.manage",
            "legal_entity.read", "legal_entity.manage",
            "brand.read", "brand.manage",
            "outlet.read", "outlet.manage",
            "kitchen.read", "kitchen.manage",
            "product.read", "product.manage",
            "menu.read", "menu.manage",
            "orders.order.read", "orders.order.manage",
            "payment.read", "payment.manage",
            "customer.read", "customer.manage",
            "complaint.read", "complaint.manage",
            "content.read", "content.manage",
            "recruitment.read", "recruitment.manage",
            "hr.employee.read", "hr.employee.manage",
            "notification.read", "notification.manage",
            "file.read", "file.manage",
            "integration.provider.read", "integration.provider.manage");

    @Test
    void migrationsSeedPermissionCatalogForEveryActiveMvpModule() throws Exception {
        String databaseName = "ikal_active_mvp_permissions_" + UUID.randomUUID().toString().replace("-", "");
        createDatabase(databaseName);
        String jdbcUrl = "jdbc:postgresql://%s:%d/%s"
                .formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(5432), databaseName);

        Flyway flyway = Flyway.configure()
                .dataSource(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .load();
        flyway.migrate();
        flyway.validate();

        Set<String> actualCodes = new HashSet<>();
        try (Connection connection =
                        DriverManager.getConnection(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(
                        """
                        SELECT code, domain, resource, action, description_en, description_ar
                        FROM permissions
                        """)) {
            while (result.next()) {
                String code = result.getString("code");
                if (REQUIRED_CODES.contains(code)) {
                    actualCodes.add(code);
                    assertThat(result.getString("domain")).isNotBlank();
                    assertThat(result.getString("resource")).isNotBlank();
                    assertThat(result.getString("action")).isIn("read", "manage", "resolve");
                    assertThat(result.getString("description_en")).isNotBlank();
                    assertThat(result.getString("description_ar")).isNotBlank();
                }
            }
        }

        assertThat(actualCodes).containsExactlyInAnyOrderElementsOf(REQUIRED_CODES);
    }

    private static void createDatabase(String databaseName) throws Exception {
        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            statement.execute("CREATE DATABASE " + databaseName);
        }
    }
}
