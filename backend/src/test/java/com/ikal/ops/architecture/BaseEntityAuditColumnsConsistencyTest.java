package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add {@code created_by}, {@code updated_by}, {@code deleted_by}, {@code
 * created_at}, {@code updated_at}, {@code deleted_at}, and {@code version} consistently.
 *
 * <p>SKB §34 / BaseEntity — every soft-deletable entity table has the full audit column set.
 */
@Tag("unit")
class BaseEntityAuditColumnsConsistencyTest {

    private static final Path MIGRATION_DIR =
            Path.of("src", "main", "resources", "db", "migration");
    private static final Path V36 =
            MIGRATION_DIR.resolve("V36__add_base_entity_audit_columns_consistently.sql");
    private static final Path CONSTRAINTS_STRATEGY =
            Path.of("docs", "database", "DATABASE_CONSTRAINTS_STRATEGY.md");
    private static final Path TIMESTAMP_STANDARDS =
            Path.of("docs", "database", "TIMESTAMP_STANDARDS.md");
    private static final Path MIGRATION_POLICY = Path.of("docs", "database", "MIGRATION_POLICY.md");
    private static final Path BASE_ENTITY =
            Path.of("src", "main", "java", "com", "ikal", "ops", "common", "domain", "BaseEntity.java");

    private static final List<String> SOFT_DELETABLE_TABLES = List.of(
            "ikal_companies",
            "brands",
            "legal_entities",
            "app_users",
            "roles",
            "permissions",
            "role_permissions",
            "user_roles",
            "access_scopes",
            "user_access_scopes",
            "departments",
            "cost_centers",
            "outlets",
            "kitchens",
            "brand_kitchens",
            "legal_entity_certificates");

    private static final List<String> AUDIT_COLUMNS = List.of(
            "created_at",
            "created_by",
            "updated_at",
            "updated_by",
            "deleted_at",
            "deleted_by",
            "version");

    @Test
    void should_shipV36BaseEntityAuditColumnsConsistencyMigration() throws IOException {
        String sql = Files.readString(V36, StandardCharsets.UTF_8);

        assertThat(V36).exists().isRegularFile();
        assertThat(sql)
                .contains("Add created_by, updated_by, deleted_by, created_at, updated_at")
                .contains("deleted_at, and version consistently")
                .contains("ADD COLUMN IF NOT EXISTS created_at")
                .contains("ADD COLUMN IF NOT EXISTS created_by")
                .contains("ADD COLUMN IF NOT EXISTS updated_at")
                .contains("ADD COLUMN IF NOT EXISTS updated_by")
                .contains("ADD COLUMN IF NOT EXISTS deleted_at")
                .contains("ADD COLUMN IF NOT EXISTS deleted_by")
                .contains("ADD COLUMN IF NOT EXISTS version")
                .contains("updated_at >= created_at")
                .contains("version >= 0")
                .contains("Append-only");

        for (String table : SOFT_DELETABLE_TABLES) {
            assertThat(sql)
                    .as("V36 must ensure audit columns on %s", table)
                    .containsIgnoringCase("ALTER TABLE " + table);
            assertThat(sql)
                    .as("V36 must ensure updated_after_created on %s", table)
                    .contains("ck_" + table + "_updated_after_created");
        }
    }

    @Test
    void baseEntityDefinesFullAuditFieldSet() throws IOException {
        String source = Files.readString(BASE_ENTITY, StandardCharsets.UTF_8);

        assertThat(source)
                .contains("created_at")
                .contains("created_by")
                .contains("updated_at")
                .contains("updated_by")
                .contains("deleted_at")
                .contains("deleted_by")
                .contains("@Version")
                .contains("version");
    }

    @Test
    void migrationCorpusNamesAllAuditColumnsForSoftDeletableTables() throws IOException {
        String allSql = readAllMigrationSql();

        for (String table : SOFT_DELETABLE_TABLES) {
            for (String column : AUDIT_COLUMNS) {
                // Column must appear in migrations (create or ALTER) for the table's lifecycle.
                assertThat(allSql)
                        .as("Expected column %s for soft-deletable table coverage", column)
                        .contains(column);
            }
            assertThat(allSql)
                    .as("updated_after_created for %s", table)
                    .contains("ck_" + table + "_updated_after_created");
            assertThat(allSql)
                    .as("version_non_negative for %s", table)
                    .contains("ck_" + table + "_version_non_negative");
            assertThat(allSql)
                    .as("soft-delete pair for %s", table)
                    .contains("ck_" + table + "_deleted_by_requires_deleted_at")
                    .contains("ck_" + table + "_deleted_at_requires_deleted_by");
        }
    }

    @Test
    void appendOnlyTablesAreExcludedFromFullBaseEntityAuditSetInV36() throws IOException {
        String sql = Files.readString(V36, StandardCharsets.UTF_8);

        assertThat(sql)
                .doesNotContain("ALTER TABLE audit_events")
                .doesNotContain("ALTER TABLE security_events")
                .contains("audit_events, security_events");
    }

    @Test
    void should_documentConsistentBaseEntityAuditColumns() throws IOException {
        String constraints = Files.readString(CONSTRAINTS_STRATEGY, StandardCharsets.UTF_8);
        String timestamps = Files.readString(TIMESTAMP_STANDARDS, StandardCharsets.UTF_8);
        String policy = Files.readString(MIGRATION_POLICY, StandardCharsets.UTF_8);

        String phrase =
                "Add `created_by`, `updated_by`, `deleted_by`, `created_at`, `updated_at`, `deleted_at`, and `version` consistently";

        assertThat(constraints)
                .contains(phrase)
                .contains("V36__add_base_entity_audit_columns_consistently.sql");

        assertThat(timestamps)
                .contains(phrase)
                .contains("V36__add_base_entity_audit_columns_consistently.sql");

        assertThat(policy)
                .contains(phrase)
                .contains("V36__add_base_entity_audit_columns_consistently.sql");
    }

    @Test
    void v36IsIdempotentAndNonDestructive() throws IOException {
        String sql = Files.readString(V36, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("ADD COLUMN IF NOT EXISTS")
                .contains("IF NOT EXISTS")
                .contains("pg_constraint")
                .doesNotContain("DROP TABLE")
                .doesNotContain("DROP COLUMN")
                .doesNotContain("TRUNCATE")
                .doesNotContain("DELETE FROM");
    }

    private static String readAllMigrationSql() throws IOException {
        try (Stream<Path> files = Files.list(MIGRATION_DIR)) {
            return files.filter(path -> path.getFileName().toString().endsWith(".sql"))
                    .sorted()
                    .map(path -> {
                        try {
                            return Files.readString(path, StandardCharsets.UTF_8);
                        } catch (IOException exception) {
                            throw new IllegalStateException("Unable to read " + path, exception);
                        }
                    })
                    .collect(Collectors.joining(System.lineSeparator()));
        }
    }
}
