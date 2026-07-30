package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add database constraints for optimistic-lock version values.
 *
 * <p>SKB §34 / OPTIMISTIC_LOCKING_STRATEGY — mutable entity {@code version} columns are {@code
 * BIGINT NOT NULL DEFAULT 0} with {@code CHECK (version >= 0)}.
 */
@Tag("unit")
class OptimisticLockVersionConstraintsTest {

    private static final Path MIGRATION_DIR =
            Path.of("src", "main", "resources", "db", "migration");
    private static final Path V34 =
            MIGRATION_DIR.resolve("V34__add_optimistic_lock_version_constraints.sql");
    private static final Path V4 = MIGRATION_DIR.resolve("V4__add_base_audit_columns.sql");
    private static final Path LOCKING_STRATEGY =
            Path.of("docs", "database", "OPTIMISTIC_LOCKING_STRATEGY.md");
    private static final Path CONSTRAINTS_STRATEGY =
            Path.of("docs", "database", "DATABASE_CONSTRAINTS_STRATEGY.md");
    private static final Path MIGRATION_POLICY = Path.of("docs", "database", "MIGRATION_POLICY.md");
    private static final Path BASE_ENTITY =
            Path.of("src", "main", "java", "com", "ikal", "ops", "common", "domain", "BaseEntity.java");

    private static final List<String> VERSION_CONSTRAINTS = List.of(
            "ck_ikal_companies_version_non_negative",
            "ck_brands_version_non_negative",
            "ck_legal_entities_version_non_negative",
            "ck_app_users_version_non_negative",
            "ck_roles_version_non_negative",
            "ck_permissions_version_non_negative",
            "ck_role_permissions_version_non_negative",
            "ck_user_roles_version_non_negative",
            "ck_access_scopes_version_non_negative",
            "ck_user_access_scopes_version_non_negative",
            "ck_departments_version_non_negative",
            "ck_cost_centers_version_non_negative",
            "ck_outlets_version_non_negative",
            "ck_kitchens_version_non_negative",
            "ck_brand_kitchens_version_non_negative",
            "ck_legal_entity_certificates_version_non_negative");

    /** Matches {@code version BIGINT ...} column declarations (not domain comments alone). */
    private static final Pattern VERSION_COLUMN = Pattern.compile(
            "\\bversion\\s+BIGINT\\b", Pattern.CASE_INSENSITIVE);

    @Test
    void should_shipV34OptimisticLockVersionConstraintsMigration() throws IOException {
        String sql = Files.readString(V34, StandardCharsets.UTF_8);

        assertThat(V34).exists().isRegularFile();
        assertThat(sql)
                .contains("Add database constraints for optimistic-lock version values")
                .contains("ikal_optimistic_lock_version")
                .contains("ck_ikal_optimistic_lock_version_value")
                .contains("VALUE >= 0")
                .contains("BIGINT")
                .contains("ck_<table>_version_non_negative")
                .contains("IF NOT EXISTS");

        for (String constraint : VERSION_CONSTRAINTS) {
            assertThat(sql)
                    .as("V34 must ensure %s", constraint)
                    .contains(constraint);
        }
    }

    @Test
    void foundationAuditMigrationAddsVersionWithNonNegativeChecks() throws IOException {
        String sql = Files.readString(V4, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("ADD COLUMN version BIGINT NOT NULL DEFAULT 0")
                .contains("ck_ikal_companies_version_non_negative")
                .contains("ck_brands_version_non_negative")
                .contains("ck_legal_entities_version_non_negative")
                .contains("ck_app_users_version_non_negative")
                .contains("ck_roles_version_non_negative")
                .contains("ck_permissions_version_non_negative")
                .contains("CHECK (version >= 0)");
    }

    @Test
    void everyVersionBigintColumnHasNonNegativeConstraintInMigrations() throws IOException {
        String allSql = readAllMigrationSql();

        // Count version column declarations and constraints.
        int versionColumns = countMatches(VERSION_COLUMN, allSql);
        assertThat(versionColumns).isGreaterThanOrEqualTo(VERSION_CONSTRAINTS.size());

        for (String constraint : VERSION_CONSTRAINTS) {
            assertThat(allSql)
                    .as("Expected version non-negative constraint %s", constraint)
                    .contains(constraint);
        }

        // Domain artifact from V34.
        assertThat(allSql)
                .contains("ikal_optimistic_lock_version")
                .contains("ck_ikal_optimistic_lock_version_value");
    }

    @Test
    void baseEntityUsesJpaVersionForOptimisticLocking() throws IOException {
        String source = Files.readString(BASE_ENTITY, StandardCharsets.UTF_8);

        assertThat(source)
                .contains("@Version")
                .contains("@Column(name = \"version\"")
                .contains("protected Long version");
    }

    @Test
    void should_documentOptimisticLockVersionConstraints() throws IOException {
        String locking = Files.readString(LOCKING_STRATEGY, StandardCharsets.UTF_8);
        String constraints = Files.readString(CONSTRAINTS_STRATEGY, StandardCharsets.UTF_8);
        String policy = Files.readString(MIGRATION_POLICY, StandardCharsets.UTF_8);

        assertThat(locking)
                .contains("Add database constraints for optimistic-lock version values")
                .contains("ikal_optimistic_lock_version")
                .contains("ck_<table>_version_non_negative")
                .contains("V34__add_optimistic_lock_version_constraints.sql")
                .contains("check (version >= 0)");

        assertThat(constraints)
                .contains("Add database constraints for optimistic-lock version values")
                .contains("ikal_optimistic_lock_version")
                .contains("V34");

        assertThat(policy)
                .contains("Add database constraints for optimistic-lock version values")
                .contains("V34__add_optimistic_lock_version_constraints.sql");
    }

    @Test
    void v34IsIdempotentAndNonDestructive() throws IOException {
        String sql = Files.readString(V34, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("IF NOT EXISTS")
                .contains("pg_constraint")
                .contains("pg_type")
                .doesNotContain("DROP TABLE")
                .doesNotContain("DROP COLUMN")
                .doesNotContain("TRUNCATE")
                .doesNotContain("DELETE FROM");
    }

    @Test
    void versionRuleIsDistinctFromQuantityDomains() throws IOException {
        String v34 = Files.readString(V34, StandardCharsets.UTF_8);

        assertThat(v34)
                .contains("Quantity vs version")
                .contains("Not a business quantity")
                .doesNotContain("CREATE DOMAIN ikal_nonnegative_int_quantity")
                .doesNotContain("CREATE DOMAIN ikal_nonnegative_quantity");
    }

    private static int countMatches(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        int count = 0;
        while (matcher.find()) {
            count++;
        }
        return count;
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
