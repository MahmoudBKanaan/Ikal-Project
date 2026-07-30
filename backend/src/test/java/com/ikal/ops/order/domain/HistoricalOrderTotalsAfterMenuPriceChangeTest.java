package com.ikal.ops.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.menu.domain.MenuItemPrice;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Regression coverage for SKB historical pricing and immutable placed-order totals. */
@Tag("unit")
class HistoricalOrderTotalsAfterMenuPriceChangeTest {

    @Test
    void changingCurrentMenuPriceDoesNotChangePlacedOrderLineOrAggregateTotals() {
        UUID menuItemId = UUID.randomUUID();
        MenuItemPrice currentCatalogPrice = new MenuItemPrice(
                menuItemId,
                null,
                null,
                new BigDecimal("25.0000"),
                "SAR",
                false,
                LocalDate.of(2026, 1, 1),
                null);
        OrderItem historicalLine = new OrderItem(
                UUID.randomUUID(),
                menuItemId,
                null,
                "Chicken Burger",
                "برجر دجاج",
                2,
                currentCatalogPrice.getPrice());
        Order historicalOrder = order();
        historicalOrder.place(Instant.parse("2026-07-15T10:00:00Z"));

        currentCatalogPrice.changePrice(new BigDecimal("40.0000"), "SAR", false);

        assertThat(currentCatalogPrice.getPrice()).isEqualByComparingTo("40.0000");
        assertThat(historicalLine.getUnitPrice()).isEqualByComparingTo("25.0000");
        assertThat(historicalLine.getTotalPrice()).isEqualByComparingTo("50.0000");
        assertHistoricalTotals(historicalOrder);

        assertThatThrownBy(() -> historicalOrder.reprice(
                        new BigDecimal("80.0000"),
                        BigDecimal.ZERO,
                        new BigDecimal("10.0000"),
                        new BigDecimal("13.5000"),
                        new BigDecimal("103.5000")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("order must be DRAFT but was PLACED");
        assertHistoricalTotals(historicalOrder);
    }

    @Test
    void laterCatalogCurrencyAndTaxModeChangesDoNotRewriteHistoricalOrderCurrencyOrTotals() {
        MenuItemPrice currentCatalogPrice = new MenuItemPrice(
                UUID.randomUUID(),
                null,
                null,
                new BigDecimal("50.0000"),
                "SAR",
                false,
                LocalDate.of(2026, 1, 1),
                null);
        Order historicalOrder = order();
        historicalOrder.place(Instant.parse("2026-07-15T10:00:00Z"));

        currentCatalogPrice.changePrice(new BigDecimal("15.0000"), "USD", true);

        assertThat(currentCatalogPrice.getCurrency()).isEqualTo("USD");
        assertThat(currentCatalogPrice.isTaxIncluded()).isTrue();
        assertThat(historicalOrder.getCurrency()).isEqualTo("SAR");
        assertHistoricalTotals(historicalOrder);
    }

    private static void assertHistoricalTotals(Order order) {
        assertThat(order.getSubtotal()).isEqualByComparingTo("50.0000");
        assertThat(order.getDiscountTotal()).isEqualByComparingTo("5.0000");
        assertThat(order.getDeliveryFee()).isEqualByComparingTo("10.0000");
        assertThat(order.getTaxTotal()).isEqualByComparingTo("8.2500");
        assertThat(order.getGrandTotal()).isEqualByComparingTo("63.2500");
    }

    private static Order order() {
        return new Order(
                UUID.randomUUID(),
                null,
                UUID.randomUUID(),
                UUID.randomUUID(),
                null,
                UUID.randomUUID(),
                UUID.randomUUID(),
                OrderType.DELIVERY,
                new BigDecimal("50.0000"),
                new BigDecimal("5.0000"),
                new BigDecimal("10.0000"),
                new BigDecimal("8.2500"),
                new BigDecimal("63.2500"),
                "SAR",
                null);
    }
}
