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
 * Guards SKB rule: Add database soft-delete columns to every soft-deletable entity table.
 *
 * <p>SKB §34.5 / SOFT_DELETE_STRATEGY — mutable entities have {@code deleted_at} / {@code
 * deleted_by}; append-only event tables do not.
 */
@Tag("unit")
class SoftDeleteColumnsOnEntityTablesTest {

    private static final Path MIGRATION_DIR =
            Path.of("src", "main", "resources", "db", "migration");
    private static final Path V35 =
            MIGRATION_DIR.resolve("V35__add_soft_delete_columns_to_entity_tables.sql");
    private static final Path V4 = MIGRATION_DIR.resolve("V4__add_base_audit_columns.sql");
    private static final Path V5 = MIGRATION_DIR.resolve("V5__enforce_soft_delete_columns.sql");
    private static final Path SOFT_DELETE_STRATEGY =
            Path.of("docs", "database", "SOFT_DELETE_STRATEGY.md");
    private static final Path CONSTRAINTS_STRATEGY =
            Path.of("docs", "database", "DATABASE_CONSTRAINTS_STRATEGY.md");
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

    private static final List<String> APPEND_ONLY_TABLES = List.of("audit_events", "security_events");

    @Test
    void should_shipV35SoftDeleteColumnsMigration() throws IOException {
        String sql = Files.readString(V35, StandardCharsets.UTF_8);

        assertThat(V35).exists().isRegularFile();
        assertThat(sql)
                .contains("Add database soft-delete columns to every soft-deletable entity table")
                .contains("ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ")
                .contains("ADD COLUMN IF NOT EXISTS deleted_by UUID")
                .contains("deleted_by IS NULL OR deleted_at IS NOT NULL")
                .contains("deleted_at IS NULL OR deleted_by IS NOT NULL")
                .contains("NOT soft-deletable")
                .contains("audit_events")
                .contains("security_events");

        for (String table : SOFT_DELETABLE_TABLES) {
            assertThat(sql)
                    .as("V35 must cover soft-deletable table %s", table)
                    .containsIgnoringCase("ALTER TABLE " + table);
            assertThat(sql)
                    .as("V35 must name pair constraints for %s", table)
                    .contains("ck_" + table + "_deleted_by_requires_deleted_at")
                    .contains("ck_" + table + "_deleted_at_requires_deleted_by");
        }
    }

    @Test
    void foundationMigrationsIntroduceSoftDeleteColumnsAndPairChecks() throws IOException {
        String v4 = Files.readString(V4, StandardCharsets.UTF_8);
        String v5 = Files.readString(V5, StandardCharsets.UTF_8);

        assertThat(v4)
                .contains("ADD COLUMN deleted_at TIMESTAMPTZ")
                .contains("ADD COLUMN deleted_by UUID")
                .contains("ck_ikal_companies_deleted_by_requires_deleted_at")
                .contains("ck_brands_deleted_by_requires_deleted_at");

        assertThat(v5)
                .contains("ck_ikal_companies_deleted_at_requires_deleted_by")
                .contains("ck_brands_deleted_at_requires_deleted_by")
                .contains("CHECK (deleted_at IS NULL OR deleted_by IS NOT NULL)");
    }

    @Test
    void allSoftDeletableTablesHaveSoftDeleteColumnsInMigrationCorpus() throws IOException {
        String allSql = readAllMigrationSql();

        for (String table : SOFT_DELETABLE_TABLES) {
            assertThat(allSql)
                    .as("Table %s must define deleted_at / deleted_by somewhere in migrations", table)
                    .containsIgnoringCase(table);
            assertThat(allSql)
                    .as("Table %s soft-delete pair constraints", table)
                    .contains("ck_" + table + "_deleted_by_requires_deleted_at")
                    .contains("ck_" + table + "_deleted_at_requires_deleted_by");
        }
    }

    @Test
    void appendOnlyEventTablesDoNotGetSoftDeleteColumnsInV35() throws IOException {
        String v35 = Files.readString(V35, StandardCharsets.UTF_8);

        for (String table : APPEND_ONLY_TABLES) {
            assertThat(v35)
                    .as("V35 must not ALTER append-only table %s for soft-delete", table)
                    .doesNotContain("ALTER TABLE " + table);
        }

        assertThat(v35)
                .contains("audit_events, security_events")
                .contains("NOT soft-deletable");
    }

    @Test
    void baseEntityExposesSoftDeleteColumnsAndBehavior() throws IOException {
        String source = Files.readString(BASE_ENTITY, StandardCharsets.UTF_8);

        assertThat(source)
                .contains("deleted_at")
                .contains("deleted_by")
                .contains("markDeleted")
                .contains("restore")
                .contains("isDeleted");
    }

    @Test
    void should_documentSoftDeleteColumnsOnEntityTables() throws IOException {
        String softDelete = Files.readString(SOFT_DELETE_STRATEGY, StandardCharsets.UTF_8);
        String constraints = Files.readString(CONSTRAINTS_STRATEGY, StandardCharsets.UTF_8);
        String policy = Files.readString(MIGRATION_POLICY, StandardCharsets.UTF_8);

        assertThat(softDelete)
                .contains("Add database soft-delete columns to every soft-deletable entity table")
                .contains("V35__add_soft_delete_columns_to_entity_tables.sql")
                .contains("deleted_at")
                .contains("deleted_by")
                .contains("audit_events")
                .contains("security_events");

        assertThat(constraints)
                .contains("Add database soft-delete columns to every soft-deletable entity table")
                .contains("V35");

        assertThat(policy)
                .contains("Add database soft-delete columns to every soft-deletable entity table")
                .contains("V35__add_soft_delete_columns_to_entity_tables.sql");
    }

    @Test
    void v35IsIdempotentAndNonDestructive() throws IOException {
        String sql = Files.readString(V35, StandardCharsets.UTF_8);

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
