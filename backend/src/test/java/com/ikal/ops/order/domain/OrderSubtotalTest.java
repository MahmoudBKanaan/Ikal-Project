package com.ikal.ops.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
class OrderSubtotalTest {
    @Test
    void retainsTheServerAuthoritativeSubtotalIncludingZero() {
        assertThat(order(new BigDecimal("125.5000"), new BigDecimal("125.5000")).getSubtotal())
                .isEqualByComparingTo("125.5000");
        assertThat(order(BigDecimal.ZERO, BigDecimal.ZERO).getSubtotal())
                .isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void rejectsMissingNegativeOverScaleAndOverPrecisionSubtotals() {
        assertInvalidSubtotal(null);
        assertInvalidSubtotal(new BigDecimal("-0.0001"));
        assertInvalidSubtotal(new BigDecimal("1.00001"));
        assertInvalidSubtotal(new BigDecimal("1234567890123456.1234"));
    }

    @Test
    void subtotalCanBeRepricedAtomicallyOnlyWhileDraft() {
        Order order = order(new BigDecimal("10.0000"), new BigDecimal("10.0000"));

        order.reprice(new BigDecimal("20.0000"), BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, new BigDecimal("20.0000"));
        assertThat(order.getSubtotal()).isEqualByComparingTo("20.0000");

        assertThatThrownBy(() -> order.reprice(new BigDecimal("30.0000"), BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("99.0000")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("grandTotal is inconsistent");
        assertThat(order.getSubtotal()).isEqualByComparingTo("20.0000");

        order.place(Instant.parse("2026-07-14T10:00:00Z"));
        assertThatThrownBy(() -> order.reprice(new BigDecimal("30.0000"), BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("30.0000")))
                .isInstanceOf(IllegalStateException.class);
        assertThat(order.getSubtotal()).isEqualByComparingTo("20.0000");
    }

    @Test
    void discountCannotExceedSubtotal() {
        assertThatThrownBy(() -> new Order(UUID.randomUUID(), null, UUID.randomUUID(), null, null,
                null, UUID.randomUUID(), OrderType.PICKUP, new BigDecimal("10.0000"),
                new BigDecimal("10.0001"), BigDecimal.ZERO, new BigDecimal("1.0000"),
                new BigDecimal("0.9999"), "SAR", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("discountTotal exceeds subtotal");
    }

    @Test
    void mapsSubtotalToRequiredNumericNineteenFourAndDatabaseChecks() throws Exception {
        Column column = Order.class.getDeclaredField("subtotal").getAnnotation(Column.class);
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(Order.class.getDeclaredField("subtotal").getType()).isEqualTo(BigDecimal.class);
        assertThat(column.name()).isEqualTo("subtotal");
        assertThat(column.nullable()).isFalse();
        assertThat(column.precision()).isEqualTo(19);
        assertThat(column.scale()).isEqualTo(4);
        assertThat(migration).contains("subtotal NUMERIC(19,4) NOT NULL");
        assertThat(migration).contains("subtotal>=0");
        assertThat(migration).contains("discount_total<=subtotal");
        assertThat(migration).contains(
                "grand_total=subtotal-discount_total+delivery_fee+tax_total");
    }

    private static void assertInvalidSubtotal(BigDecimal subtotal) {
        assertThatThrownBy(() -> order(subtotal, BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("subtotal is invalid");
    }

    private static Order order(BigDecimal subtotal, BigDecimal grandTotal) {
        return new Order(UUID.randomUUID(), null, UUID.randomUUID(), null, null, null,
                UUID.randomUUID(), OrderType.PICKUP, subtotal, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, grandTotal, "SAR", null);
    }
}
