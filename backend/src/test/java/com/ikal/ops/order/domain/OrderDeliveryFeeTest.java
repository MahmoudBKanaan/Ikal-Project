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
class OrderDeliveryFeeTest {
    @Test
    void retainsZeroAndPositiveServerCalculatedDeliveryFees() {
        assertThat(order(BigDecimal.ZERO, new BigDecimal("100.0000")).getDeliveryFee())
                .isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(order(new BigDecimal("15.7500"), new BigDecimal("115.7500"))
                .getDeliveryFee()).isEqualByComparingTo("15.7500");
    }

    @Test
    void rejectsMissingNegativeOverScaleAndOverPrecisionDeliveryFees() {
        assertInvalidDeliveryFee(null);
        assertInvalidDeliveryFee(new BigDecimal("-0.0001"));
        assertInvalidDeliveryFee(new BigDecimal("1.00001"));
        assertInvalidDeliveryFee(new BigDecimal("1234567890123456.1234"));
    }

    @Test
    void deliveryFeeMustParticipateInTheAuthoritativeGrandTotal() {
        assertThatThrownBy(() -> order(new BigDecimal("15.0000"), new BigDecimal("100.0000")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("grandTotal is inconsistent");
    }

    @Test
    void deliveryFeeCanBeRepricedAtomicallyOnlyWhileDraft() {
        Order order = order(new BigDecimal("10.0000"), new BigDecimal("110.0000"));

        order.reprice(new BigDecimal("100.0000"), BigDecimal.ZERO,
                new BigDecimal("20.0000"), BigDecimal.ZERO, new BigDecimal("120.0000"));
        assertThat(order.getDeliveryFee()).isEqualByComparingTo("20.0000");

        assertThatThrownBy(() -> order.reprice(new BigDecimal("100.0000"), BigDecimal.ZERO,
                new BigDecimal("30.0000"), BigDecimal.ZERO, new BigDecimal("99.0000")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("grandTotal is inconsistent");
        assertThat(order.getDeliveryFee()).isEqualByComparingTo("20.0000");

        order.place(Instant.parse("2026-07-14T10:00:00Z"));
        assertThatThrownBy(() -> order.reprice(new BigDecimal("100.0000"), BigDecimal.ZERO,
                new BigDecimal("30.0000"), BigDecimal.ZERO, new BigDecimal("130.0000")))
                .isInstanceOf(IllegalStateException.class);
        assertThat(order.getDeliveryFee()).isEqualByComparingTo("20.0000");
    }

    @Test
    void mapsDeliveryFeeToRequiredNumericNineteenFourAndDatabaseChecks() throws Exception {
        Column column = Order.class.getDeclaredField("deliveryFee").getAnnotation(Column.class);
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(Order.class.getDeclaredField("deliveryFee").getType())
                .isEqualTo(BigDecimal.class);
        assertThat(column.name()).isEqualTo("delivery_fee");
        assertThat(column.nullable()).isFalse();
        assertThat(column.precision()).isEqualTo(19);
        assertThat(column.scale()).isEqualTo(4);
        assertThat(migration).contains("delivery_fee NUMERIC(19,4) NOT NULL");
        assertThat(migration).contains("delivery_fee>=0");
        assertThat(migration).contains(
                "grand_total=subtotal-discount_total+delivery_fee+tax_total");
    }

    private static void assertInvalidDeliveryFee(BigDecimal deliveryFee) {
        assertThatThrownBy(() -> order(deliveryFee, BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("deliveryFee is invalid");
    }

    private static Order order(BigDecimal deliveryFee, BigDecimal grandTotal) {
        return new Order(UUID.randomUUID(), null, UUID.randomUUID(), null, null, null,
                UUID.randomUUID(), OrderType.DELIVERY, new BigDecimal("100.0000"),
                BigDecimal.ZERO, deliveryFee, BigDecimal.ZERO, grandTotal, "SAR", null);
    }
}
