package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.order.dto.CreateOrderCommand;
import java.math.BigDecimal;
import java.util.Arrays;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class DefaultOrderGrandTotalCalculatorTest {
    private final OrderGrandTotalCalculator calculator = new DefaultOrderGrandTotalCalculator();

    @Test
    void calculatesGrandTotalFromBackendCalculatedComponents() {
        BigDecimal grandTotal = calculator.calculate(
                money("100.0000"), money("20.0000"), money("12.0000"), money("13.8000"));

        assertThat(grandTotal).isEqualByComparingTo("105.8000");
        assertThat(grandTotal.scale()).isEqualTo(4);
    }

    @Test
    void supportsZeroPayableOrderAndZeroOptionalCharges() {
        assertThat(calculator.calculate(
                money("25.0000"), money("25.0000"), money("0.0000"), money("0.0000")))
                .isEqualByComparingTo("0.0000");
        assertThat(calculator.calculate(
                money("25.0000"), money("0.0000"), money("0.0000"), money("0.0000")))
                .isEqualByComparingTo("25.0000");
    }

    @Test
    void rejectsDiscountAboveSubtotal() {
        assertThatThrownBy(() -> calculator.calculate(
                money("10.0000"), money("10.0001"), money("0.0000"), money("0.0000")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("discountTotal exceeds subtotal");
    }

    @Test
    void rejectsMissingNegativeAndOverScaleComponents() {
        assertThatThrownBy(() -> calculator.calculate(
                null, money("0.0000"), money("0.0000"), money("0.0000")))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("amount is required");
        assertThatThrownBy(() -> calculator.calculate(
                money("10.0000"), money("-0.0001"), money("0.0000"), money("0.0000")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("money amount must not be negative");
        assertThatThrownBy(() -> calculator.calculate(
                money("10.0000"), money("0.0000"), money("1.00001"), money("0.0000")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at most 4 decimal places");
    }

    @Test
    void rejectsGrandTotalPrecisionOverflow() {
        assertThatThrownBy(() -> calculator.calculate(
                money("999999999999999.9999"), money("0.0000"),
                money("0.0001"), money("0.0000")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("numeric(19, 4)");
    }

    @Test
    void clientOrderCommandContainsNoAuthoritativeGrandTotalField() {
        assertThat(Arrays.stream(CreateOrderCommand.class.getRecordComponents())
                .map(component -> component.getName()))
                .doesNotContain("grandTotal", "orderTotal", "total");
    }

    private static BigDecimal money(String value) {
        return new BigDecimal(value);
    }
}
