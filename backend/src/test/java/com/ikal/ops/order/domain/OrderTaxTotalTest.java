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
class OrderTaxTotalTest {
    @Test
    void retainsZeroAndPositiveServerCalculatedTaxTotals() {
        assertThat(order(BigDecimal.ZERO, new BigDecimal("100.0000")).getTaxTotal())
                .isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(order(new BigDecimal("15.0000"), new BigDecimal("115.0000"))
                .getTaxTotal()).isEqualByComparingTo("15.0000");
    }

    @Test
    void rejectsMissingNegativeOverScaleAndOverPrecisionTaxTotals() {
        assertInvalidTaxTotal(null);
        assertInvalidTaxTotal(new BigDecimal("-0.0001"));
        assertInvalidTaxTotal(new BigDecimal("1.00001"));
        assertInvalidTaxTotal(new BigDecimal("1234567890123456.1234"));
    }

    @Test
    void taxTotalMustParticipateInTheAuthoritativeGrandTotal() {
        assertThatThrownBy(() -> order(new BigDecimal("15.0000"), new BigDecimal("100.0000")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("grandTotal is inconsistent");
    }

    @Test
    void taxTotalCanBeRepricedAtomicallyOnlyWhileDraft() {
        Order order = order(new BigDecimal("10.0000"), new BigDecimal("110.0000"));

        order.reprice(new BigDecimal("100.0000"), BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("20.0000"), new BigDecimal("120.0000"));
        assertThat(order.getTaxTotal()).isEqualByComparingTo("20.0000");

        assertThatThrownBy(() -> order.reprice(new BigDecimal("100.0000"), BigDecimal.ZERO,
                BigDecimal.ZERO, new BigDecimal("30.0000"), new BigDecimal("99.0000")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("grandTotal is inconsistent");
        assertThat(order.getTaxTotal()).isEqualByComparingTo("20.0000");

        order.place(Instant.parse("2026-07-14T10:00:00Z"));
        assertThatThrownBy(() -> order.reprice(new BigDecimal("100.0000"), BigDecimal.ZERO,
                BigDecimal.ZERO, new BigDecimal("30.0000"), new BigDecimal("130.0000")))
                .isInstanceOf(IllegalStateException.class);
        assertThat(order.getTaxTotal()).isEqualByComparingTo("20.0000");
    }

    @Test
    void mapsTaxTotalToRequiredNumericNineteenFourAndDatabaseChecks() throws Exception {
        Column column = Order.class.getDeclaredField("taxTotal").getAnnotation(Column.class);
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(Order.class.getDeclaredField("taxTotal").getType())
                .isEqualTo(BigDecimal.class);
        assertThat(column.name()).isEqualTo("tax_total");
        assertThat(column.nullable()).isFalse();
        assertThat(column.precision()).isEqualTo(19);
        assertThat(column.scale()).isEqualTo(4);
        assertThat(migration).contains("tax_total NUMERIC(19,4) NOT NULL");
        assertThat(migration).contains("tax_total>=0");
        assertThat(migration).contains(
                "grand_total=subtotal-discount_total+delivery_fee+tax_total");
    }

    private static void assertInvalidTaxTotal(BigDecimal taxTotal) {
        assertThatThrownBy(() -> order(taxTotal, BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("taxTotal is invalid");
    }

    private static Order order(BigDecimal taxTotal, BigDecimal grandTotal) {
        return new Order(UUID.randomUUID(), null, UUID.randomUUID(), null, null, null,
                UUID.randomUUID(), OrderType.PICKUP, new BigDecimal("100.0000"),
                BigDecimal.ZERO, BigDecimal.ZERO, taxTotal, grandTotal, "SAR", null);
    }
}
