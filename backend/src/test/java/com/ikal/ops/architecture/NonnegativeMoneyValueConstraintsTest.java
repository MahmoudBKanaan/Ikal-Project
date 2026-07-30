package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add database constraints for nonnegative money values.
 *
 * <p>SKB §34.4 / MONEY_COLUMN_STANDARDS — money amounts default to {@code >= 0} at the database
 * boundary (domain and/or named CHECK). Signed amounts are an explicit exception.
 */
@Tag("unit")
class NonnegativeMoneyValueConstraintsTest {

    private static final Path MIGRATION_DIR =
            Path.of("src", "main", "resources", "db", "migration");
    private static final Path V32 =
            MIGRATION_DIR.resolve("V32__add_nonnegative_money_value_constraints.sql");
    private static final Path MONEY_STANDARDS = Path.of("docs", "database", "MONEY_COLUMN_STANDARDS.md");
    private static final Path CONSTRAINTS_STRATEGY =
            Path.of("docs", "database", "DATABASE_CONSTRAINTS_STRATEGY.md");
    private static final Path MIGRATION_POLICY = Path.of("docs", "database", "MIGRATION_POLICY.md");
    private static final Path MONEY_VALUES = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "money", "MoneyValues.java");

    /**
     * Money-like column declarations: {@code foo_amount NUMERIC(19, 4)} or {@code amount
     * NUMERIC(19, 4)} (not version, capacity, etc.).
     */
    private static final Pattern MONEY_AMOUNT_COLUMN = Pattern.compile(
            "\\b((?:[a-z0-9_]+_)?amount|[a-z0-9_]*price[a-z0-9_]*|[a-z0-9_]*_total|[a-z0-9_]*balance[a-z0-9_]*)"
                    + "\\s+NUMERIC\\s*\\(\\s*19\\s*,\\s*4\\s*\\)",
            Pattern.CASE_INSENSITIVE);

    @Test
    void should_shipV32NonnegativeMoneyValueConstraintsMigration() throws IOException {
        String sql = Files.readString(V32, StandardCharsets.UTF_8);

        assertThat(V32).exists().isRegularFile();
        assertThat(sql)
                .contains("Add database constraints for nonnegative money values")
                .contains("ikal_nonnegative_money")
                .contains("ck_ikal_nonnegative_money_value")
                .contains("VALUE >= 0")
                .contains("NUMERIC(19, 4)")
                .contains("ck_<table>_<column>_non_negative")
                .contains("ikal_currency_code")
                .contains("char_length(VALUE) = 3")
                .contains("Signed exception");
    }

    @Test
    void nonnegativeMoneyDomainIsIdempotentAndNonDestructive() throws IOException {
        String sql = Files.readString(V32, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("IF NOT EXISTS")
                .contains("pg_type")
                .contains("CREATE DOMAIN ikal_nonnegative_money")
                .doesNotContain("DROP TABLE")
                .doesNotContain("DROP COLUMN")
                .doesNotContain("TRUNCATE")
                .doesNotContain("DELETE FROM");
    }

    @Test
    void moneyAmountColumnsMustCarryNonNegativeConstraints() throws IOException {
        String allSql = readAllMigrationSql();
        Matcher matcher = MONEY_AMOUNT_COLUMN.matcher(allSql);
        List<String> moneyColumns = new ArrayList<>();
        while (matcher.find()) {
            moneyColumns.add(matcher.group(1));
        }

        // Today there may be zero money tables; when any appear they must be constrained.
        for (String column : moneyColumns) {
            String nonNegativeName = column.toLowerCase() + "_non_negative";
            assertThat(allSql)
                    .as(
                            "Money column '%s' must have a non-negative CHECK "
                                    + "(ck_*_%s or domain ikal_nonnegative_money)",
                            column,
                            nonNegativeName)
                    .satisfiesAnyOf(
                            sql -> assertThat(sql).containsIgnoringCase(nonNegativeName),
                            sql -> assertThat(sql).contains("ikal_nonnegative_money"),
                            sql -> assertThat(sql).containsIgnoringCase(column + " >= 0"),
                            sql -> assertThat(sql).containsIgnoringCase(column + ">= 0"));
        }

        // Domain always present as the foundation constraint artifact.
        assertThat(allSql)
                .contains("ikal_nonnegative_money")
                .contains("ck_ikal_nonnegative_money_value");
    }

    @Test
    void applicationMoneyUtilitiesDefaultToNonNegative() throws IOException {
        String source = Files.readString(MONEY_VALUES, StandardCharsets.UTF_8);

        assertThat(source)
                .contains("requireNonNegative")
                .contains("money amount must not be negative")
                .contains("allowNegative")
                .contains("numeric(19, 4)");
    }

    @Test
    void should_documentNonnegativeMoneyValueConstraints() throws IOException {
        String money = Files.readString(MONEY_STANDARDS, StandardCharsets.UTF_8);
        String constraints = Files.readString(CONSTRAINTS_STRATEGY, StandardCharsets.UTF_8);
        String policy = Files.readString(MIGRATION_POLICY, StandardCharsets.UTF_8);

        assertThat(money)
                .contains("Add database constraints for nonnegative money values")
                .contains("ikal_nonnegative_money")
                .contains("ck_<table>_<column>_non_negative")
                .contains("V32__add_nonnegative_money_value_constraints.sql")
                .contains("amount >= 0");

        assertThat(constraints)
                .contains("Add database constraints for nonnegative money values")
                .contains("ikal_nonnegative_money")
                .contains("V32");

        assertThat(policy)
                .contains("Add database constraints for nonnegative money values")
                .contains("V32__add_nonnegative_money_value_constraints.sql");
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
