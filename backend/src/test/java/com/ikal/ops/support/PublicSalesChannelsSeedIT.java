package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class PublicSalesChannelsSeedIT extends BaseIntegrationTest {

    @Test
    void migrationsSeedTheFiveActivePublicSalesChannels() throws Exception {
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
                        SELECT code, name_en, name_ar, type, status
                        FROM sales_channels
                        WHERE type = 'PUBLIC'
                        ORDER BY code
                        """)) {
            List<String> codes = new ArrayList<>();
            while (result.next()) {
                codes.add(result.getString("code"));
                assertThat(result.getString("name_en")).isNotBlank();
                assertThat(result.getString("name_ar")).isNotBlank();
                assertThat(result.getString("status")).isEqualTo("ACTIVE");
            }
            assertThat(codes).containsExactly("DRIVE_THROUGH", "IKAL_APP", "IN_BRANCH", "PHONE", "WHATSAPP");
        }
    }
}
