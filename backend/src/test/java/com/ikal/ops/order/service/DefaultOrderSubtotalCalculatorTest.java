package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.order.dto.CreateOrderCommand;
import com.ikal.ops.order.dto.ServerPricedOrderItem;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class DefaultOrderSubtotalCalculatorTest {
    private final OrderSubtotalCalculator calculator = new DefaultOrderSubtotalCalculator();

    @Test
    void calculatesSubtotalFromServerResolvedBasePricesDeltasAndQuantities() {
        BigDecimal subtotal = calculator.calculate(List.of(
                item("25.0000", List.of("2.5000"), List.of("1.0000"), 2),
                item("10.0000", List.of(), List.of("-1.5000"), 3)));

        assertThat(subtotal).isEqualByComparingTo("82.5000");
        assertThat(subtotal.scale()).isEqualTo(4);
    }

    @Test
    void supportsFreeItemsAndFreeSelections() {
        assertThat(calculator.calculate(List.of(item(
                "0.0000", List.of("0.0000"), List.of(), 2))))
                .isEqualByComparingTo("0.0000");
    }

    @Test
    void rejectsMissingEmptyAndNullItemCollections() {
        assertThatThrownBy(() -> calculator.calculate(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("items are required");
        assertThatThrownBy(() -> calculator.calculate(List.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("items are required");
        assertThatThrownBy(() -> calculator.calculate(Arrays.asList((ServerPricedOrderItem) null)))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("item is required");
    }

    @Test
    void rejectsNegativeResolvedUnitPriceAfterSignedSelections() {
        ServerPricedOrderItem item = item("2.0000", List.of("-3.0000"), List.of(), 1);

        assertThatThrownBy(() -> calculator.calculate(List.of(item)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("resolved unit price must not be negative");
    }

    @Test
    void rejectsLineAndSubtotalPrecisionOverflow() {
        assertThatThrownBy(() -> calculator.calculate(List.of(item(
                "999999999999999.9999", List.of(), List.of(), 999))))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("numeric(19, 4)");

        ServerPricedOrderItem maximum = item(
                "999999999999999.9999", List.of(), List.of(), 1);
        assertThatThrownBy(() -> calculator.calculate(List.of(maximum, maximum)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("numeric(19, 4)");
    }

    @Test
    void validatesServerResolvedPriceInputsAndQuantity() {
        assertThatThrownBy(() -> new ServerPricedOrderItem(
                new BigDecimal("-1.0000"), List.of(), List.of(), 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("money amount must not be negative");
        assertThatThrownBy(() -> new ServerPricedOrderItem(
                BigDecimal.ONE, List.of(new BigDecimal("1.00001")), List.of(), 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at most 4 decimal places");
        assertThatThrownBy(() -> new ServerPricedOrderItem(
                BigDecimal.ONE, List.of(), List.of(), 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("quantity is invalid");
    }

    @Test
    void clientOrderCommandContainsNoAuthoritativeMonetaryFields() {
        assertThat(Arrays.stream(CreateOrderCommand.class.getRecordComponents())
                .map(component -> component.getName()))
                .doesNotContain("subtotal", "unitPrice", "modifierPriceDelta", "grandTotal");
    }

    private static ServerPricedOrderItem item(String base, List<String> modifiers,
            List<String> specifications, int quantity) {
        return new ServerPricedOrderItem(new BigDecimal(base),
                modifiers.stream().map(BigDecimal::new).toList(),
                specifications.stream().map(BigDecimal::new).toList(), quantity);
    }
}
