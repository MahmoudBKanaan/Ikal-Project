package com.ikal.ops.common.validation;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link ValidCurrency} / {@link ValidCurrencyValidator}.
 *
 * <p><strong>Add currency validation for SAR-first behavior.</strong>
 */
@Tag("unit")
class ValidCurrencyValidatorTest {

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void acceptsNullAndValidIsoCodes() {
        assertThat(validator.validate(new CurrencyRequest(null))).isEmpty();
        assertThat(validator.validate(new CurrencyRequest("SAR"))).isEmpty();
        assertThat(validator.validate(new CurrencyRequest("usd"))).isEmpty();
        assertThat(validator.validate(new CurrencyRequest("EUR"))).isEmpty();
    }

    @Test
    void rejectsBlankMalformedAndUnknown() {
        assertThat(validator.validate(new CurrencyRequest(""))).isNotEmpty();
        assertThat(validator.validate(new CurrencyRequest("  "))).isNotEmpty();
        assertThat(validator.validate(new CurrencyRequest("US"))).isNotEmpty();
        assertThat(validator.validate(new CurrencyRequest("ZZZ"))).isNotEmpty();
    }

    @Test
    void sarOnly_rejectsNonSar() {
        assertThat(validator.validate(new SarOnlyRequest("SAR"))).isEmpty();
        assertThat(validator.validate(new SarOnlyRequest("sar"))).isEmpty();
        assertThat(validator.validate(new SarOnlyRequest("USD"))).isNotEmpty();
    }

    @Test
    void sarFirstSupportedOnly_rejectsUsd() {
        assertThat(validator.validate(new SarFirstRequest("SAR"))).isEmpty();
        assertThat(validator.validate(new SarFirstRequest("USD"))).isNotEmpty();
    }

    private record CurrencyRequest(@ValidCurrency String currency) {
    }

    private record SarOnlyRequest(@ValidCurrency(sarOnly = true) String currency) {
    }

    private record SarFirstRequest(@ValidCurrency(sarFirstSupportedOnly = true) String currency) {
    }
}
