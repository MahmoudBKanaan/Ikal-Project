package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.money.MoneyConstants;
import com.ikal.ops.common.money.MoneyValues;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add money value validation utilities.
 *
 * <p>SKB §34.4 — numeric(19, 4) money validation helpers.
 */
@Tag("unit")
class MoneyValueValidationUtilitiesTest {

    private static final Path MONEY_VALUES =
            Path.of("src", "main", "java", "com", "ikal", "ops", "common", "money", "MoneyValues.java");
    private static final Path MONEY_CONSTANTS =
            Path.of("src", "main", "java", "com", "ikal", "ops", "common", "money", "MoneyConstants.java");
    private static final Path VALID_MONEY = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "validation", "ValidMoney.java");
    private static final Path MONEY_DOCS = Path.of("docs", "database", "MONEY_COLUMN_STANDARDS.md");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");

    @Test
    void should_documentMoneyValueValidationUtilities() throws IOException {
        String values = Files.readString(MONEY_VALUES, StandardCharsets.UTF_8);
        String constants = Files.readString(MONEY_CONSTANTS, StandardCharsets.UTF_8);
        String annotation = Files.readString(VALID_MONEY, StandardCharsets.UTF_8);
        String moneyDocs = Files.readString(MONEY_DOCS, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(values)
                .contains("Add money value validation utilities")
                .contains("requireValid")
                .contains("fitsNumeric19_4")
                .contains("fromDouble")
                .doesNotContain("double amount");

        assertThat(constants)
                .contains("Add money value validation utilities")
                .contains("SCALE = 4")
                .contains("PRECISION = 19");

        assertThat(annotation)
                .contains("Add money value validation utilities")
                .contains("allowNegative");

        assertThat(moneyDocs)
                .contains("### Money value validation utilities (mandatory)")
                .contains("**Add money value validation utilities.**")
                .contains("MoneyValues");

        assertThat(standards)
                .contains("### Money value validation utilities (mandatory)")
                .contains("**Add money value validation utilities.**");
    }

    @Test
    void should_enforceNumeric19_4AtRuntime() {
        assertThat(MoneyConstants.SCALE).isEqualTo(4);
        assertThat(MoneyConstants.PRECISION).isEqualTo(19);
        assertThat(MoneyValues.requireValid(new BigDecimal("1.25"))).isEqualByComparingTo("1.2500");
        assertThatThrownBy(() -> MoneyValues.requireValid(new BigDecimal("1.23456")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> MoneyValues.fromDouble(1.0))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
