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
 * Guards SKB rule: Add database constraints for valid status values where practical.
 *
 * <p>SKB §34 / ENUM_STORAGE_STRATEGY — stable status enums get {@code CHECK (status IN (...))}
 * constraints in addition to non-blank checks.
 */
@Tag("unit")
class ValidStatusValueConstraintsTest {

    private static final Path MIGRATION_DIR =
            Path.of("src", "main", "resources", "db", "migration");
    private static final Path V30 =
            MIGRATION_DIR.resolve("V30__add_valid_status_value_constraints.sql");
    private static final Path CONSTRAINTS_STRATEGY =
            Path.of("docs", "database", "DATABASE_CONSTRAINTS_STRATEGY.md");
    private static final Path ENUM_STRATEGY = Path.of("docs", "database", "ENUM_STORAGE_STRATEGY.md");
    private static final Path MIGRATION_POLICY = Path.of("docs", "database", "MIGRATION_POLICY.md");

    private static final List<String> VALID_STATUS_CONSTRAINTS = List.of(
            "ck_ikal_companies_status_valid",
            "ck_brands_status_valid",
            "ck_legal_entities_status_valid",
            "ck_app_users_status_valid",
            "ck_roles_status_valid",
            "ck_legal_entity_certificates_status_valid",
            "ck_outlets_status_valid",
            "ck_kitchens_status_valid",
            "ck_brand_kitchens_status_valid");

    @Test
    void should_shipV30ValidStatusValueConstraintsMigration() throws IOException {
        String sql = Files.readString(V30, StandardCharsets.UTF_8);

        assertThat(V30).exists().isRegularFile();
        assertThat(sql)
                .contains("Add database constraints for valid status values where practical")
                .contains("Where practical (this migration)")
                .contains("Deferred: departments / cost_centers");

        for (String constraint : VALID_STATUS_CONSTRAINTS) {
            assertThat(sql)
                    .as("V30 must define %s", constraint)
                    .contains(constraint);
        }
    }

    @Test
    void validStatusConstraintsMatchStableDomainEnums() throws IOException {
        String sql = Files.readString(V30, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("ck_ikal_companies_status_valid")
                .contains("status IN ('ACTIVE', 'SUSPENDED')")
                .contains("ck_brands_status_valid")
                .contains("status IN ('ACTIVE', 'INACTIVE')")
                .contains("ck_legal_entities_status_valid")
                .contains("ck_app_users_status_valid")
                .contains("status IN ('ACTIVE', 'DISABLED')")
                .contains("ck_roles_status_valid")
                .contains("ck_legal_entity_certificates_status_valid")
                .contains("status IN ('ACTIVE', 'EXPIRED')")
                .contains("ck_outlets_status_valid")
                .contains("ck_kitchens_status_valid")
                .contains("ck_brand_kitchens_status_valid");

        // Domain enums that back the V30 allowed sets.
        assertThat(Files.readString(
                        Path.of(
                                "src",
                                "main",
                                "java",
                                "com",
                                "ikal",
                                "ops",
                                "brand",
                                "domain",
                                "BrandStatus.java"),
                        StandardCharsets.UTF_8))
                .contains("ACTIVE")
                .contains("INACTIVE");
        assertThat(Files.readString(
                        Path.of(
                                "src",
                                "main",
                                "java",
                                "com",
                                "ikal",
                                "ops",
                                "security",
                                "domain",
                                "UserStatus.java"),
                        StandardCharsets.UTF_8))
                .contains("ACTIVE")
                .contains("DISABLED");
        assertThat(Files.readString(
                        Path.of(
                                "src",
                                "main",
                                "java",
                                "com",
                                "ikal",
                                "ops",
                                "legalentity",
                                "domain",
                                "LegalEntityCertificateStatus.java"),
                        StandardCharsets.UTF_8))
                .contains("ACTIVE")
                .contains("EXPIRED");
        assertThat(Files.readString(
                        Path.of(
                                "src",
                                "main",
                                "java",
                                "com",
                                "ikal",
                                "ops",
                                "organization",
                                "domain",
                                "CompanyStatus.java"),
                        StandardCharsets.UTF_8))
                .contains("ACTIVE")
                .contains("SUSPENDED");
    }

    @Test
    void nonblankStatusChecksRemainAlongsideValidStatusConstraints() throws IOException {
        String allSql = readAllMigrationSql();

        // Baseline non-empty status checks (pre-V30).
        assertThat(allSql)
                .contains("ck_ikal_companies_status_not_blank")
                .contains("ck_brands_status_not_blank")
                .contains("ck_legal_entities_status_not_blank")
                .contains("ck_app_users_status_not_blank")
                .contains("ck_roles_status_not_blank")
                .contains("ck_outlets_status_not_blank")
                .contains("ck_kitchens_status_not_blank")
                .contains("ck_legal_entity_certificates_status_not_blank");

        // Allowed-value checks (V30).
        for (String constraint : VALID_STATUS_CONSTRAINTS) {
            assertThat(allSql).contains(constraint);
        }
    }

    @Test
    void deferredTablesWithoutDomainEnumsDoNotGetPrematureAllowedValueChecks() throws IOException {
        String sql = Files.readString(V30, StandardCharsets.UTF_8);

        assertThat(sql)
                .doesNotContain("ck_departments_status_valid")
                .doesNotContain("ck_cost_centers_status_valid")
                .contains("Deferred: departments / cost_centers");
    }

    @Test
    void should_documentValidStatusValueConstraints() throws IOException {
        String constraints = Files.readString(CONSTRAINTS_STRATEGY, StandardCharsets.UTF_8);
        String enums = Files.readString(ENUM_STRATEGY, StandardCharsets.UTF_8);
        String policy = Files.readString(MIGRATION_POLICY, StandardCharsets.UTF_8);

        assertThat(constraints)
                .contains("Add database constraints for valid status values where practical")
                .contains("ck_<table>_status_valid")
                .contains("V30")
                .contains("ck_brands_status_valid");

        assertThat(enums)
                .contains("Add database constraints for valid status values where practical")
                .contains("V30__add_valid_status_value_constraints.sql")
                .contains("ck_<table>_status_valid");

        assertThat(policy)
                .contains("Add database constraints for valid status values where practical")
                .contains("V30__add_valid_status_value_constraints.sql");
    }

    @Test
    void validStatusConstraintsAreIdempotentAndNonDestructive() throws IOException {
        String sql = Files.readString(V30, StandardCharsets.UTF_8);

        assertThat(sql)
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
