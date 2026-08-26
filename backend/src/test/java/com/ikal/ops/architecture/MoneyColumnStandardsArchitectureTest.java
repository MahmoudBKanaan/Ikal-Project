package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class MoneyColumnStandardsArchitectureTest {

    private static final Path MAIN_JAVA_DIR = Path.of("src/main/java");
    private static final Path MIGRATION_DIR = Path.of("src/main/resources/db/migration");
    private static final Pattern FLOATING_POINT_MONEY_FIELD = Pattern.compile(
            "(double|Double|float|Float)\\s+[A-Za-z0-9_]*(amount|price|cost|salary|tax|vat|balance|total|subtotal|discount|commission|fee|payment)[A-Za-z0-9_]*",
            Pattern.CASE_INSENSITIVE);

    @Test
    void mainCodeDoesNotUseFloatingPointTypesForMoneyFields() throws IOException {
        List<Path> javaFiles;
        try (Stream<Path> files = Files.walk(MAIN_JAVA_DIR)) {
            javaFiles = files.filter(path -> path.toString().endsWith(".java")).toList();
        }

        assertThat(javaFiles).isNotEmpty();

        for (Path javaFile : javaFiles) {
            String source = Files.readString(javaFile);

            assertThat(source)
                    .as("Use BigDecimal instead of floating-point types for money fields: %s", javaFile)
                    .doesNotContainPattern(FLOATING_POINT_MONEY_FIELD);
        }
    }

    @Test
    void migrationsDoNotUseFloatingPointDatabaseTypesForMoneyOrQuantities() throws IOException {
        List<Path> migrations;
        try (Stream<Path> files = Files.list(MIGRATION_DIR)) {
            migrations = files.filter(path -> path.getFileName().toString().endsWith(".sql")).toList();
        }

        assertThat(migrations).isNotEmpty();

        for (Path migration : migrations) {
            String normalized = Files.readString(migration)
                    .replaceAll("(?s)/\\*.*?\\*/", " ")
                    .replaceAll("(?m)--.*$", " ")
                    .toUpperCase();

            assertThat(normalized)
                    .as("Use NUMERIC for money and precise quantities, not floating SQL types: %s",
                            migration.getFileName())
                    .doesNotContain(" DOUBLE PRECISION")
                    .doesNotContain(" REAL")
                    .doesNotContain(" FLOAT");
        }
    }

    @Test
    void migrationsDefineNonnegativeMoneyDomainConstraint() throws IOException {
        // Add database constraints for nonnegative money values.
        Path migration = MIGRATION_DIR.resolve("V32__add_nonnegative_money_value_constraints.sql");
        String sql = Files.readString(migration);

        assertThat(migration).exists().isRegularFile();
        assertThat(sql)
                .contains("Add database constraints for nonnegative money values")
                .contains("CREATE DOMAIN ikal_nonnegative_money AS NUMERIC(19, 4)")
                .contains("ck_ikal_nonnegative_money_value")
                .contains("VALUE >= 0");
    }
}
