package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class DatabaseConstraintsStrategyArchitectureTest {

    private static final Path MIGRATION_DIR = Path.of("src/main/resources/db/migration");
    private static final Pattern ADDED_CONSTRAINT =
            Pattern.compile("ADD\\s+CONSTRAINT\\s+([a-zA-Z0-9_]+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern KB_CONSTRAINT_NAME =
            Pattern.compile("(pk|fk|uq|ck)_[a-z][a-z0-9_]*");

    @Test
    void migrationAddedConstraintsUseKnowledgeBaseNamingConvention() throws IOException {
        String migrationSql = readAllMigrationSql();
        var matcher = ADDED_CONSTRAINT.matcher(migrationSql);
        int constraintCount = 0;

        while (matcher.find()) {
            constraintCount++;
            assertThat(matcher.group(1))
                    .as("Database constraints must use pk_, fk_, uq_, or ck_ lowercase snake_case names")
                    .matches(KB_CONSTRAINT_NAME);
        }

        assertThat(constraintCount).isGreaterThanOrEqualTo(20);
    }

    @Test
    void foundationMigrationsDefineRequiredConstraintCategories() throws IOException {
        String migrationSql = readAllMigrationSql();

        assertThat(migrationSql)
                .contains("NOT NULL")
                .contains("UNIQUE")
                .contains("REFERENCES ikal_companies(id)")
                .contains("REFERENCES brands(id)")
                .contains("ADD CONSTRAINT ck_ikal_companies_code_not_blank")
                .contains("ADD CONSTRAINT ck_brands_brand_code_not_blank")
                // Add database constraints for nonblank bilingual names
                .contains("ck_ikal_companies_name_en_not_blank")
                .contains("ck_ikal_companies_name_ar_not_blank")
                .contains("ck_brands_name_en_not_blank")
                .contains("ck_brands_name_ar_not_blank")
                .contains("ck_legal_entities_legal_name_en_not_blank")
                .contains("ck_legal_entities_legal_name_ar_not_blank")
                .contains("ck_outlets_name_en_not_blank")
                .contains("ck_outlets_name_ar_not_blank")
                .contains("ck_roles_name_ar_not_blank")
                .contains("ADD CONSTRAINT ck_legal_entities_country_code_length")
                .contains("ADD CONSTRAINT ck_app_users_external_subject_not_blank")
                .contains("ADD CONSTRAINT ck_roles_code_not_blank")
                .contains("ADD CONSTRAINT ck_permissions_code_not_blank")
                .contains("ADD CONSTRAINT ck_audit_events_action_not_blank")
                .contains("ADD CONSTRAINT ck_ikal_companies_updated_after_created")
                .contains("ADD CONSTRAINT ck_ikal_companies_deleted_at_requires_deleted_by")
                // Add database constraints for valid status values where practical
                .contains("ck_ikal_companies_status_valid")
                .contains("ck_brands_status_valid")
                .contains("ck_legal_entities_status_valid")
                .contains("ck_app_users_status_valid")
                .contains("ck_roles_status_valid")
                .contains("ck_outlets_status_valid")
                .contains("ck_kitchens_status_valid")
                .contains("ck_brand_kitchens_status_valid")
                .contains("ck_legal_entity_certificates_status_valid")
                // Add database constraints for latitude and longitude ranges
                .contains("ck_outlets_latitude_range")
                .contains("ck_outlets_longitude_range")
                .contains("latitude IS NULL OR latitude BETWEEN -90 AND 90")
                .contains("longitude IS NULL OR longitude BETWEEN -180 AND 180")
                // Add database constraints for nonnegative quantity values
                .contains("ck_kitchens_capacity_level_non_negative")
                .contains("ikal_nonnegative_int_quantity")
                .contains("ikal_nonnegative_quantity")
                // Add database constraints for optimistic-lock version values
                .contains("ck_ikal_companies_version_non_negative")
                .contains("ck_brands_version_non_negative")
                .contains("ikal_optimistic_lock_version")
                .contains("ck_ikal_optimistic_lock_version_value");
    }

    private static String readAllMigrationSql() throws IOException {
        try (Stream<Path> files = Files.list(MIGRATION_DIR)) {
            return files.filter(path -> path.getFileName().toString().endsWith(".sql"))
                    .sorted()
                    .map(DatabaseConstraintsStrategyArchitectureTest::readString)
                    .collect(Collectors.joining(System.lineSeparator()));
        }
    }

    private static String readString(Path path) {
        try {
            return Files.readString(path);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to read migration " + path, exception);
        }
    }
}
