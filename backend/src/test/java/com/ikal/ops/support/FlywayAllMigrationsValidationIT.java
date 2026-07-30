package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.Arrays;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.flywaydb.core.api.output.MigrateResult;
import org.flywaydb.core.api.output.ValidateResult;
import org.junit.jupiter.api.Test;

class FlywayAllMigrationsValidationIT extends BaseIntegrationTest {

    private static final Path MIGRATIONS = Path.of("src/main/resources/db/migration");
    private static final Pattern VERSIONED_MIGRATION = Pattern.compile("^V([1-9]\\d*)__.+\\.sql$");

    @Test
    void flywayValidatesEveryVersionedMigrationAgainstFreshPostgresDatabase() throws Exception {
        Set<String> discoveredVersions = discoverMigrationVersions();
        String databaseName = "ikal_flyway_validation_" + UUID.randomUUID().toString().replace("-", "");
        createDatabase(databaseName);

        String validationJdbcUrl = "jdbc:postgresql://%s:%d/%s"
                .formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(5432), databaseName);
        Flyway flyway = Flyway.configure()
                .dataSource(validationJdbcUrl, POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .load();

        MigrateResult migrateResult = flyway.migrate();
        ValidateResult validateResult = flyway.validateWithResult();
        MigrationInfo[] applied = flyway.info().applied();

        Set<String> appliedVersions = Arrays.stream(applied)
                .filter(MigrationInfo::isVersioned)
                .map(info -> info.getVersion().getVersion())
                .collect(java.util.stream.Collectors.toCollection(() -> new TreeSet<>(
                        (left, right) -> Integer.compare(Integer.parseInt(left), Integer.parseInt(right)))));

        assertThat(migrateResult.success).isTrue();
        assertThat(migrateResult.migrationsExecuted).isEqualTo(discoveredVersions.size());
        assertThat(validateResult.validationSuccessful).isTrue();
        assertThat(validateResult.invalidMigrations).isEmpty();
        assertThat(validateResult.validateCount).isEqualTo(discoveredVersions.size());
        assertThat(flyway.info().pending()).isEmpty();
        assertThat(appliedVersions).containsExactlyElementsOf(discoveredVersions);
        assertThat(Arrays.asList(applied))
                .allSatisfy(info -> {
                    assertThat(info.isChecksumMatching()).as(info.getScript()).isTrue();
                    assertThat(info.isDescriptionMatching()).as(info.getScript()).isTrue();
                    assertThat(info.isTypeMatching()).as(info.getScript()).isTrue();
                });
    }

    private static Set<String> discoverMigrationVersions() throws Exception {
        Set<String> versions = new TreeSet<>((left, right) -> Integer.compare(
                Integer.parseInt(left), Integer.parseInt(right)));

        try (var files = Files.list(MIGRATIONS)) {
            for (Path migration : files.filter(Files::isRegularFile).toList()) {
                Matcher matcher = VERSIONED_MIGRATION.matcher(migration.getFileName().toString());
                assertThat(matcher.matches())
                        .as("Every migration resource must be a versioned SQL file: %s", migration.getFileName())
                        .isTrue();
                assertThat(versions.add(matcher.group(1)))
                        .as("Duplicate Flyway version V%s", matcher.group(1))
                        .isTrue();
            }
        }

        assertThat(versions).isNotEmpty();
        return versions;
    }

    private static void createDatabase(String databaseName) throws Exception {
        try (Connection connection = DriverManager.getConnection(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
                Statement statement = connection.createStatement()) {
            statement.execute("CREATE DATABASE " + databaseName);
        }
    }
}
