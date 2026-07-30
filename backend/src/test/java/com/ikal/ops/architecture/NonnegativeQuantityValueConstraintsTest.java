package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add database constraints for nonnegative quantity values.
 *
 * <p>SKB §18.5 / §20.2 / §34 — quantity-like columns default to {@code >= 0} at the database
 * boundary (domain and/or named CHECK). Optimistic-lock {@code version} is a separate rule.
 */
@Tag("unit")
class NonnegativeQuantityValueConstraintsTest {

    private static final Path MIGRATION_DIR =
            Path.of("src", "main", "resources", "db", "migration");
    private static final Path V23 =
            MIGRATION_DIR.resolve("V23__create_outlets_kitchens_and_brand_kitchens.sql");
    private static final Path V33 =
            MIGRATION_DIR.resolve("V33__add_nonnegative_quantity_value_constraints.sql");
    private static final Path CONSTRAINTS_STRATEGY =
            Path.of("docs", "database", "DATABASE_CONSTRAINTS_STRATEGY.md");
    private static final Path MIGRATION_POLICY = Path.of("docs", "database", "MIGRATION_POLICY.md");
    private static final Path MONEY_STANDARDS = Path.of("docs", "database", "MONEY_COLUMN_STANDARDS.md");
    private static final Path KITCHEN_DOMAIN =
            Path.of("src", "main", "java", "com", "ikal", "ops", "kitchen", "domain", "Kitchen.java");

    @Test
    void should_shipV33NonnegativeQuantityValueConstraintsMigration() throws IOException {
        String sql = Files.readString(V33, StandardCharsets.UTF_8);

        assertThat(V33).exists().isRegularFile();
        assertThat(sql)
                .contains("Add database constraints for nonnegative quantity values")
                .contains("ikal_nonnegative_int_quantity")
                .contains("ck_ikal_nonnegative_int_quantity_value")
                .contains("ikal_nonnegative_quantity")
                .contains("ck_ikal_nonnegative_quantity_value")
                .contains("VALUE >= 0")
                .contains("ck_kitchens_capacity_level_non_negative")
                .contains("capacity_level IS NULL OR capacity_level >= 0")
                .contains("ck_<table>_<column>_non_negative")
                .contains("version (optimistic lock)");
    }

    @Test
    void kitchensCapacityLevelIsNonnegativeAtCreationAndEnsuredInV33() throws IOException {
        String v23 = Files.readString(V23, StandardCharsets.UTF_8);
        String v33 = Files.readString(V33, StandardCharsets.UTF_8);

        assertThat(v23)
                .contains("capacity_level INTEGER")
                .contains("ck_kitchens_capacity_level_non_negative")
                .contains("capacity_level IS NULL OR capacity_level >= 0");

        assertThat(v33)
                .contains("ck_kitchens_capacity_level_non_negative")
                .contains("IF NOT EXISTS")
                .contains("COMMENT ON CONSTRAINT ck_kitchens_capacity_level_non_negative");
    }

    @Test
    void domainKitchenValidationMirrorsDatabaseNonnegativeCapacity() throws IOException {
        String domain = Files.readString(KITCHEN_DOMAIN, StandardCharsets.UTF_8);

        assertThat(domain)
                .contains("capacityLevel")
                .contains("capacityLevel must be non-negative")
                .contains("capacityLevel < 0");
    }

    @Test
    void should_documentNonnegativeQuantityValueConstraints() throws IOException {
        String constraints = Files.readString(CONSTRAINTS_STRATEGY, StandardCharsets.UTF_8);
        String policy = Files.readString(MIGRATION_POLICY, StandardCharsets.UTF_8);
        String money = Files.readString(MONEY_STANDARDS, StandardCharsets.UTF_8);

        assertThat(constraints)
                .contains("Add database constraints for nonnegative quantity values")
                .contains("ikal_nonnegative_int_quantity")
                .contains("ikal_nonnegative_quantity")
                .contains("ck_kitchens_capacity_level_non_negative")
                .contains("V33");

        assertThat(policy)
                .contains("Add database constraints for nonnegative quantity values")
                .contains("V33__add_nonnegative_quantity_value_constraints.sql");

        assertThat(money)
                .contains("nonnegative quantity values")
                .contains("V33");
    }

    @Test
    void v33IsIdempotentAndNonDestructive() throws IOException {
        String sql = Files.readString(V33, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("IF NOT EXISTS")
                .contains("pg_type")
                .contains("pg_constraint")
                .doesNotContain("DROP TABLE")
                .doesNotContain("DROP COLUMN")
                .doesNotContain("TRUNCATE")
                .doesNotContain("DELETE FROM");
    }

    @Test
    void quantityDomainsAreDistinctFromMoneyAndVersionRules() throws IOException {
        String allSql = readAllMigrationSql();

        assertThat(allSql)
                .contains("ikal_nonnegative_money")
                .contains("ikal_nonnegative_int_quantity")
                .contains("ikal_nonnegative_quantity")
                .contains("ck_kitchens_capacity_level_non_negative")
                .contains("ck_kitchens_version_non_negative");

        // Quantity migration must not redefine money domain.
        String v33 = Files.readString(V33, StandardCharsets.UTF_8);
        assertThat(v33)
                .doesNotContain("CREATE DOMAIN ikal_nonnegative_money")
                .contains("Not quantity")
                .contains("version (optimistic lock)");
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
