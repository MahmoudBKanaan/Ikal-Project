package com.ikal.ops.common.validation;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link ValidMoney} / {@link ValidMoneyValidator}.
 *
 * <p><strong>Add money value validation utilities.</strong>
 */
@Tag("unit")
class ValidMoneyValidatorTest {

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void acceptsNullAndValidNonNegativeAmounts() {
        assertThat(validator.validate(new PriceRequest(null))).isEmpty();
        assertThat(validator.validate(new PriceRequest(new BigDecimal("0")))).isEmpty();
        assertThat(validator.validate(new PriceRequest(new BigDecimal("10.5000")))).isEmpty();
        assertThat(validator.validate(new PriceRequest(new BigDecimal("1.2345")))).isEmpty();
    }

    @Test
    void rejectsNegativeExcessScaleAndPrecision() {
        assertThat(validator.validate(new PriceRequest(new BigDecimal("-1")))).isNotEmpty();
        assertThat(validator.validate(new PriceRequest(new BigDecimal("1.23456")))).isNotEmpty();
        assertThat(validator.validate(new PriceRequest(new BigDecimal("1234567890123456.1234"))))
                .isNotEmpty();
    }

    @Test
    void allowNegative_acceptsSignedAmounts() {
        assertThat(validator.validate(new AdjustmentRequest(new BigDecimal("-5.25")))).isEmpty();
        assertThat(validator.validate(new AdjustmentRequest(new BigDecimal("1.23456")))).isNotEmpty();
    }

    @Test
    void violationMessage_isPresent() {
        Set<ConstraintViolation<PriceRequest>> violations =
                validator.validate(new PriceRequest(new BigDecimal("-0.01")));
        assertThat(violations).isNotEmpty();
        assertThat(violations.iterator().next().getMessage()).isNotBlank();
    }

    private record PriceRequest(@ValidMoney BigDecimal amount) {
    }

    private record AdjustmentRequest(@ValidMoney(allowNegative = true) BigDecimal amount) {
    }
}
