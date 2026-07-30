package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.money.Currencies;
import com.ikal.ops.common.money.CurrencyCodes;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add currency validation for SAR-first behavior.
 *
 * <p>SKB §18.1 / §34.4 — default currency SAR; ISO 4217 validation.
 */
@Tag("unit")
class CurrencySarFirstValidationUtilitiesTest {

    private static final Path CURRENCIES =
            Path.of("src", "main", "java", "com", "ikal", "ops", "common", "money", "Currencies.java");
    private static final Path CURRENCY_CODES =
            Path.of("src", "main", "java", "com", "ikal", "ops", "common", "money", "CurrencyCodes.java");
    private static final Path VALID_CURRENCY = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "validation", "ValidCurrency.java");
    private static final Path MONEY_DOCS = Path.of("docs", "database", "MONEY_COLUMN_STANDARDS.md");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");

    @Test
    void should_documentCurrencySarFirstValidationUtilities() throws IOException {
        String currencies = Files.readString(CURRENCIES, StandardCharsets.UTF_8);
        String codes = Files.readString(CURRENCY_CODES, StandardCharsets.UTF_8);
        String annotation = Files.readString(VALID_CURRENCY, StandardCharsets.UTF_8);
        String moneyDocs = Files.readString(MONEY_DOCS, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(currencies)
                .contains("Add currency validation for SAR-first behavior")
                .contains("resolve")
                .contains("resolveSarFirst")
                .contains("requireValidIso");

        assertThat(codes)
                .contains("Add currency validation for SAR-first behavior")
                .contains("SAR")
                .contains("SAR_FIRST_SUPPORTED");

        assertThat(annotation)
                .contains("Add currency validation for SAR-first behavior")
                .contains("sarOnly")
                .contains("sarFirstSupportedOnly");

        assertThat(moneyDocs)
                .contains("### Currency validation for SAR-first behavior (mandatory)")
                .contains("**Add currency validation for SAR-first behavior.**");

        assertThat(standards)
                .contains("### Currency validation for SAR-first behavior (mandatory)")
                .contains("**Add currency validation for SAR-first behavior.**");
    }

    @Test
    void should_defaultToSarAndRejectInvalidAtRuntime() {
        assertThat(CurrencyCodes.SAR).isEqualTo("SAR");
        assertThat(Currencies.resolve(null)).isEqualTo("SAR");
        assertThat(Currencies.resolveSarFirst("")).isEqualTo("SAR");
        assertThatThrownBy(() -> Currencies.resolveSarFirst("USD"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Currencies.requireValidIso("XX"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
