package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.ServerValidatedDiscount;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class DefaultOrderDiscountTotalCalculatorTest {
    private final OrderDiscountTotalCalculator calculator =
            new DefaultOrderDiscountTotalCalculator();

    @Test
    void sumsOnlyServerValidatedDiscounts() {
        BigDecimal total = calculator.calculate(new BigDecimal("100.0000"), List.of(
                discount("10.2500"), discount("4.7500"), discount("0.0000")));

        assertThat(total).isEqualByComparingTo("15.0000");
        assertThat(total.scale()).isEqualTo(4);
    }

    @Test
    void returnsZeroWhenNoDiscountsApply() {
        assertThat(calculator.calculate(new BigDecimal("50.0000"), null))
                .isEqualByComparingTo("0.0000");
        assertThat(calculator.calculate(new BigDecimal("50.0000"), List.of()))
                .isEqualByComparingTo("0.0000");
    }

    @Test
    void allowsDiscountTotalEqualToSubtotal() {
        assertThat(calculator.calculate(new BigDecimal("25.0000"),
                List.of(discount("10.0000"), discount("15.0000"))))
                .isEqualByComparingTo("25.0000");
    }

    @Test
    void rejectsDiscountTotalAboveSubtotal() {
        assertThatThrownBy(() -> calculator.calculate(new BigDecimal("20.0000"),
                List.of(discount("12.0000"), discount("8.0001"))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("discountTotal exceeds subtotal");
    }

    @Test
    void rejectsInvalidSubtotalDiscountsAndAggregateOverflow() {
        assertThatThrownBy(() -> calculator.calculate(null, List.of()))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("amount is required");
        assertThatThrownBy(() -> new ServerValidatedDiscount(new BigDecimal("-0.0001")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("money amount must not be negative");
        assertThatThrownBy(() -> new ServerValidatedDiscount(new BigDecimal("1.00001")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at most 4 decimal places");
        assertThatThrownBy(() -> calculator.calculate(new BigDecimal("100.0000"),
                Arrays.asList((ServerValidatedDiscount) null)))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("discount is required");

        ServerValidatedDiscount maximum = discount("999999999999999.9999");
        assertThatThrownBy(() -> calculator.calculate(
                new BigDecimal("999999999999999.9999"), List.of(maximum, maximum)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("numeric(19, 4)");
    }

    @Test
    void clientOrderCommandContainsNoAuthoritativeDiscountFields() {
        assertThat(Arrays.stream(CreateOrderCommand.class.getRecordComponents())
                .map(component -> component.getName()))
                .doesNotContain("discount", "discountTotal", "discountAmount");
    }

    private static ServerValidatedDiscount discount(String amount) {
        return new ServerValidatedDiscount(new BigDecimal(amount));
    }
}
