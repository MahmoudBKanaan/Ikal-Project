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
class OrderDiscountTotalTest {
    @Test
    void retainsZeroAndPositiveServerCalculatedDiscountTotals() {
        assertThat(order(BigDecimal.ZERO, new BigDecimal("100.0000")).getDiscountTotal())
                .isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(order(new BigDecimal("12.5000"), new BigDecimal("87.5000"))
                .getDiscountTotal()).isEqualByComparingTo("12.5000");
    }

    @Test
    void rejectsMissingNegativeOverScaleAndOverPrecisionDiscountTotals() {
        assertInvalidDiscount(null);
        assertInvalidDiscount(new BigDecimal("-0.0001"));
        assertInvalidDiscount(new BigDecimal("1.00001"));
        assertInvalidDiscount(new BigDecimal("1234567890123456.1234"));
    }

    @Test
    void rejectsDiscountTotalAboveSubtotal() {
        assertThatThrownBy(() -> order(new BigDecimal("100.0001"), BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("discountTotal exceeds subtotal");
    }

    @Test
    void discountCanBeRepricedAtomicallyOnlyWhileDraft() {
        Order order = order(new BigDecimal("10.0000"), new BigDecimal("90.0000"));

        order.reprice(new BigDecimal("100.0000"), new BigDecimal("20.0000"),
                BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("80.0000"));
        assertThat(order.getDiscountTotal()).isEqualByComparingTo("20.0000");

        assertThatThrownBy(() -> order.reprice(new BigDecimal("100.0000"),
                new BigDecimal("30.0000"), BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("99.0000")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("grandTotal is inconsistent");
        assertThat(order.getDiscountTotal()).isEqualByComparingTo("20.0000");

        order.place(Instant.parse("2026-07-14T10:00:00Z"));
        assertThatThrownBy(() -> order.reprice(new BigDecimal("100.0000"),
                new BigDecimal("30.0000"), BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("70.0000")))
                .isInstanceOf(IllegalStateException.class);
        assertThat(order.getDiscountTotal()).isEqualByComparingTo("20.0000");
    }

    @Test
    void mapsDiscountToRequiredNumericNineteenFourAndDatabaseChecks() throws Exception {
        Column column = Order.class.getDeclaredField("discountTotal").getAnnotation(Column.class);
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(Order.class.getDeclaredField("discountTotal").getType())
                .isEqualTo(BigDecimal.class);
        assertThat(column.name()).isEqualTo("discount_total");
        assertThat(column.nullable()).isFalse();
        assertThat(column.precision()).isEqualTo(19);
        assertThat(column.scale()).isEqualTo(4);
        assertThat(migration).contains("discount_total NUMERIC(19,4) NOT NULL");
        assertThat(migration).contains("discount_total>=0");
        assertThat(migration).contains("discount_total<=subtotal");
        assertThat(migration).contains(
                "grand_total=subtotal-discount_total+delivery_fee+tax_total");
    }

    private static void assertInvalidDiscount(BigDecimal discountTotal) {
        assertThatThrownBy(() -> order(discountTotal, BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("discountTotal is invalid");
    }

    private static Order order(BigDecimal discountTotal, BigDecimal grandTotal) {
        return new Order(UUID.randomUUID(), null, UUID.randomUUID(), null, null, null,
                UUID.randomUUID(), OrderType.PICKUP, new BigDecimal("100.0000"), discountTotal,
                BigDecimal.ZERO, BigDecimal.ZERO, grandTotal, "SAR", null);
    }
}
