package com.ikal.ops.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.order.dto.CustomerOrderSummary;
import jakarta.persistence.Column;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class OrderGrandTotalTest {
    @Test
    void retainsTheExactServerCalculatedGrandTotal() {
        Order order = order(new BigDecimal("100.0000"), new BigDecimal("10.0000"),
                new BigDecimal("5.0000"), new BigDecimal("15.0000"),
                new BigDecimal("110.0000"));

        assertThat(order.getGrandTotal()).isEqualByComparingTo("110.0000");
    }

    @Test
    void permitsAZeroGrandTotalWhenTheAuthoritativeEquationProducesZero() {
        Order order = order(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO);

        assertThat(order.getGrandTotal()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void rejectsMissingNegativeOverScaleAndOverPrecisionGrandTotals() {
        assertInvalidGrandTotal(null, "grandTotal is invalid");
        assertInvalidGrandTotal(new BigDecimal("-0.0001"), "grandTotal is invalid");
        assertInvalidGrandTotal(new BigDecimal("100.00001"), "grandTotal is invalid");
        assertInvalidGrandTotal(new BigDecimal("1234567890123456.1234"),
                "grandTotal is invalid");
    }

    @Test
    void rejectsGrandTotalThatDoesNotEqualAllAuthoritativeComponents() {
        assertInvalidGrandTotal(new BigDecimal("100.0000"), "grandTotal is inconsistent");
        assertInvalidGrandTotal(new BigDecimal("120.0000"), "grandTotal is inconsistent");
    }

    @Test
    void grandTotalCanBeRepricedAtomicallyOnlyWhileDraft() {
        Order order = standardOrder(new BigDecimal("110.0000"));

        order.reprice(new BigDecimal("200.0000"), new BigDecimal("20.0000"),
                new BigDecimal("10.0000"), new BigDecimal("30.0000"),
                new BigDecimal("220.0000"));
        assertThat(order.getGrandTotal()).isEqualByComparingTo("220.0000");

        assertThatThrownBy(() -> order.reprice(new BigDecimal("200.0000"),
                new BigDecimal("20.0000"), new BigDecimal("10.0000"),
                new BigDecimal("30.0000"), new BigDecimal("999.0000")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("grandTotal is inconsistent");
        assertThat(order.getGrandTotal()).isEqualByComparingTo("220.0000");

        order.place(Instant.parse("2026-07-14T10:00:00Z"));
        assertThatThrownBy(() -> order.reprice(BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO))
                .isInstanceOf(IllegalStateException.class);
        assertThat(order.getGrandTotal()).isEqualByComparingTo("220.0000");
    }

    @Test
    void mapsAndProjectsGrandTotalAsRequiredNumericNineteenFour() throws Exception {
        Column column = Order.class.getDeclaredField("grandTotal").getAnnotation(Column.class);
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(Order.class.getDeclaredField("grandTotal").getType())
                .isEqualTo(BigDecimal.class);
        assertThat(CustomerOrderSummary.class.getRecordComponents())
                .anySatisfy(component -> {
                    assertThat(component.getName()).isEqualTo("grandTotal");
                    assertThat(component.getType()).isEqualTo(BigDecimal.class);
                });
        assertThat(column.name()).isEqualTo("grand_total");
        assertThat(column.nullable()).isFalse();
        assertThat(column.precision()).isEqualTo(19);
        assertThat(column.scale()).isEqualTo(4);
        assertThat(migration).contains("grand_total NUMERIC(19,4) NOT NULL");
        assertThat(migration).contains("grand_total>=0");
        assertThat(migration).contains(
                "grand_total=subtotal-discount_total+delivery_fee+tax_total");
    }

    private static void assertInvalidGrandTotal(BigDecimal grandTotal, String message) {
        assertThatThrownBy(() -> standardOrder(grandTotal))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(message);
    }

    private static Order standardOrder(BigDecimal grandTotal) {
        return order(new BigDecimal("100.0000"), new BigDecimal("10.0000"),
                new BigDecimal("5.0000"), new BigDecimal("15.0000"), grandTotal);
    }

    private static Order order(BigDecimal subtotal, BigDecimal discountTotal,
            BigDecimal deliveryFee, BigDecimal taxTotal, BigDecimal grandTotal) {
        return new Order(UUID.randomUUID(), null, UUID.randomUUID(), null, null, null,
                UUID.randomUUID(), OrderType.DELIVERY, subtotal, discountTotal, deliveryFee,
                taxTotal, grandTotal, "SAR", null);
    }
}
