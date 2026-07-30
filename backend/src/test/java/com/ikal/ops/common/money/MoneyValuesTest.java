package com.ikal.ops.common.money;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link MoneyValues}.
 *
 * <p><strong>Add money value validation utilities.</strong>
 */
@Tag("unit")
class MoneyValuesTest {

    @Test
    void constants_matchNumeric19_4() {
        assertThat(MoneyConstants.SCALE).isEqualTo(4);
        assertThat(MoneyConstants.PRECISION).isEqualTo(19);
        assertThat(MoneyConstants.MAX_INTEGER_DIGITS).isEqualTo(15);
        assertThat(MoneyConstants.ZERO.scale()).isEqualTo(4);
        assertThat(MoneyConstants.ZERO).isEqualByComparingTo("0.0000");
    }

    @Test
    void requireValid_acceptsScale4NonNegativeAndNormalizes() {
        BigDecimal result = MoneyValues.requireValid(new BigDecimal("12.5"));
        assertThat(result.scale()).isEqualTo(4);
        assertThat(result).isEqualByComparingTo("12.5000");

        assertThat(MoneyValues.requireNonNegative(new BigDecimal("0"))).isEqualByComparingTo("0.0000");
        assertThat(MoneyValues.requireValid(new BigDecimal("1.2345"))).isEqualByComparingTo("1.2345");
    }

    @Test
    void requireValid_rejectsNegativeByDefault() {
        assertThatThrownBy(() -> MoneyValues.requireValid(new BigDecimal("-0.01")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must not be negative");
        assertThat(MoneyValues.isValid(new BigDecimal("-1"))).isFalse();
    }

    @Test
    void requireSigned_allowsNegative() {
        BigDecimal result = MoneyValues.requireSigned(new BigDecimal("-10.50"));
        assertThat(result).isEqualByComparingTo("-10.5000");
        assertThat(MoneyValues.isValid(new BigDecimal("-10.50"), true)).isTrue();
    }

    @Test
    void requireValid_rejectsExcessScale() {
        assertThatThrownBy(() -> MoneyValues.requireValid(new BigDecimal("1.23456")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("decimal places");
        assertThat(MoneyValues.hasValidScale(new BigDecimal("1.2345"))).isTrue();
        assertThat(MoneyValues.hasValidScale(new BigDecimal("1.23456"))).isFalse();
    }

    @Test
    void requireValid_rejectsPrecisionOverflow() {
        // 16 integer digits + 4 fractional would exceed numeric(19,4) when fixed to scale 4.
        BigDecimal tooLarge = new BigDecimal("1234567890123456.1234");
        assertThatThrownBy(() -> MoneyValues.requireValid(tooLarge))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("precision");
    }

    @Test
    void fitsNumeric19_4_boundary() {
        // 15 integer digits + 4 fractional = 19 precision at scale 4.
        BigDecimal max = new BigDecimal("123456789012345.1234");
        assertThat(MoneyValues.fitsNumeric19_4(max)).isTrue();
        assertThat(MoneyValues.requireValid(max)).isEqualByComparingTo(max);
    }

    @Test
    void parse_acceptsDecimalString_rejectsScientificAndGarbage() {
        assertThat(MoneyValues.parse("99.99")).isEqualByComparingTo("99.9900");
        assertThatThrownBy(() -> MoneyValues.parse("1e2"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("scientific");
        assertThatThrownBy(() -> MoneyValues.parse("not-a-number"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> MoneyValues.parse(" "))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void normalize_and_compare() {
        BigDecimal a = MoneyValues.normalize(new BigDecimal("1.2"));
        BigDecimal b = MoneyValues.normalize(new BigDecimal("1.20"));
        assertThat(MoneyValues.amountsEqual(a, b)).isTrue();
        assertThat(MoneyValues.compare(a, new BigDecimal("1.3"))).isLessThan(0);
    }

    @Test
    void arithmetic_normalizesResult() {
        assertThat(MoneyValues.add(new BigDecimal("1.10"), new BigDecimal("2.20")))
                .isEqualByComparingTo("3.3000");
        assertThat(MoneyValues.subtract(new BigDecimal("5.00"), new BigDecimal("1.25")))
                .isEqualByComparingTo("3.7500");
        assertThat(MoneyValues.multiply(new BigDecimal("2.50"), new BigDecimal("3")))
                .isEqualByComparingTo("7.5000");
    }

    @Test
    void fromDouble_and_fromFloat_areRejected() {
        assertThatThrownBy(() -> MoneyValues.fromDouble(1.23))
                .isInstanceOf(UnsupportedOperationException.class)
                .hasMessageContaining("double/float");
        assertThatThrownBy(() -> MoneyValues.fromFloat(1.23f))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void requireValid_rejectsNull() {
        assertThatThrownBy(() -> MoneyValues.requireValid(null))
                .isInstanceOf(NullPointerException.class);
        assertThat(MoneyValues.isValid(null)).isFalse();
    }
}
