package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class OptionalPlatformSalesChannelsSeedIT extends BaseIntegrationTest {

    @Test
    void migrationsSeedOptionalPlatformChannelsAsInactive() throws Exception {
        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .load()
                .migrate();

        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(
                        """
                        SELECT code, name_en, name_ar, status
                        FROM sales_channels
                        WHERE type = 'PLATFORM'
                        ORDER BY code
                        """)) {
            List<String> codes = new ArrayList<>();
            while (result.next()) {
                codes.add(result.getString("code"));
                assertThat(result.getString("name_en")).isNotBlank();
                assertThat(result.getString("name_ar")).isNotBlank();
                assertThat(result.getString("status")).isEqualTo("INACTIVE");
            }
            assertThat(codes).containsExactly("HUNGERSTATION", "JAHEZ");
        }

        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            statement.executeUpdate("UPDATE sales_channels SET status = 'ACTIVE' WHERE code = 'HUNGERSTATION'");
            statement.execute(Files.readString(
                    Path.of("src/main/resources/db/migration/V47__seed_platform_optional_sales_channels.sql"),
                    StandardCharsets.UTF_8));

            try (ResultSet enabled = statement.executeQuery(
                    "SELECT status FROM sales_channels WHERE code = 'HUNGERSTATION'")) {
                assertThat(enabled.next()).isTrue();
                assertThat(enabled.getString("status")).isEqualTo("ACTIVE");
            }
        }
    }
}
