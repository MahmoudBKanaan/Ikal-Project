package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class ObsoleteBrandSeedMigrationIT extends BaseIntegrationTest {

    @Test
    void allMigrationsDoNotInsertLasTapasPapelOrTillitAsCurrentBrands() throws Exception {
        String databaseName = "ikal_obsolete_brand_seed_" + UUID.randomUUID().toString().replace("-", "");
        createDatabase(databaseName);
        String jdbcUrl = "jdbc:postgresql://%s:%d/%s"
                .formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(5432), databaseName);

        Flyway flyway = Flyway.configure()
                .dataSource(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .load();
        flyway.migrate();
        flyway.validate();

        try (Connection connection =
                        DriverManager.getConnection(jdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(
                        """
                        SELECT name_en, brand_code, status
                        FROM brands
                        WHERE regexp_replace(lower(name_en), '[^a-z0-9]', '', 'g')
                                  IN ('lastapas', 'papel', 'tillit')
                           OR regexp_replace(lower(brand_code), '[^a-z0-9]', '', 'g')
                                  IN ('lastapas', 'papel', 'tillit')
                        """)) {
            assertThat(result.next())
                    .as("LasTapas, Papel, and Tillit must not exist in migrated seed data")
                    .isFalse();
        }
    }

    private static void createDatabase(String databaseName) throws Exception {
        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            statement.execute("CREATE DATABASE " + databaseName);
        }
    }
}
