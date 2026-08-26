package com.ikal.ops.accounting.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.accounting.domain.InvoiceProblemException;
import com.ikal.ops.accounting.money.InvoiceRounding;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderItem;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.vat.domain.TaxCode;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class InvoiceCalculationEngineTest {
    private final InvoiceCalculationEngine engine = new InvoiceCalculationEngine();

    @Test
    void reconcilesLineDiscountsDeliveryAndVatAgainstOrderSnapshot() throws Exception {
        UUID orderId = UUID.randomUUID();
        Order order = order("40.0000", "4.0000", "5.0000", "6.1500", "47.1500");
        OrderItem first = item(orderId, "برجر", "Burger", 2, "15.0000");
        OrderItem second = item(orderId, "بطاطس", "Fries", 1, "10.0000");
        TaxCode tax = new TaxCode(UUID.randomUUID(), UUID.randomUUID(), "VAT_S_15",
                new BigDecimal("0.150000"), "VAT", "S", LocalDate.now(), null, "ACTIVE");

        InvoiceCalculation calculation = engine.calculate(order, List.of(first, second), tax);

        assertThat(calculation.lines()).hasSize(2);
        assertThat(calculation.orderDiscountTotal()).isEqualByComparingTo("4.0000");
        assertThat(calculation.deliveryCharge()).isEqualByComparingTo("5.0000");
        assertThat(calculation.taxTotal()).isEqualByComparingTo("6.1500");
        assertThat(calculation.taxInclusiveTotal()).isEqualByComparingTo("47.1500");
        assertThat(calculation.lines().stream()
                .map(InvoiceCalculation.Line::vatAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add))
                .isEqualByComparingTo("6.1500");
        assertThat(InvoiceRounding.presentString(calculation.taxInclusiveTotal())).isEqualTo("47.15");
    }

    @Test
    void rejectsSnapshotsThatDoNotReconcile() throws Exception {
        Order order = order("40.0000", "0.0000", "0.0000", "0.0000", "40.0000");
        OrderItem item = item(UUID.randomUUID(), "برجر", "Burger", 1, "15.0000");
        assertThatThrownBy(() -> engine.calculate(order, List.of(item), null))
                .isInstanceOf(InvoiceProblemException.class);
    }

    private static Order order(String subtotal, String discount, String delivery, String tax, String grand) {
        return new Order(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), null, null,
                UUID.randomUUID(), UUID.randomUUID(), OrderType.PICKUP,
                new BigDecimal(subtotal), new BigDecimal(discount), new BigDecimal(delivery),
                new BigDecimal(tax), new BigDecimal(grand), "SAR", null);
    }

    private static OrderItem item(UUID orderId, String ar, String en, int qty, String unit)
            throws Exception {
        OrderItem item = new OrderItem(orderId, UUID.randomUUID(), null, en, ar, qty, new BigDecimal(unit));
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(item, UUID.randomUUID());
        return item;
    }
}
