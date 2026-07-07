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
                .contains("ADD CONSTRAINT ck_legal_entities_country_code_length")
                .contains("ADD CONSTRAINT ck_app_users_external_subject_not_blank")
                .contains("ADD CONSTRAINT ck_roles_code_not_blank")
                .contains("ADD CONSTRAINT ck_permissions_code_not_blank")
                .contains("ADD CONSTRAINT ck_audit_events_action_not_blank")
                .contains("ADD CONSTRAINT ck_ikal_companies_updated_after_created")
                .contains("ADD CONSTRAINT ck_ikal_companies_deleted_at_requires_deleted_by");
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
