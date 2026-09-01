package com.ikal.ops.kitchen.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ikal.ops.order.domain.Order;
import com.ikal.ops.order.domain.OrderItem;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.payment.domain.Payment;
import com.ikal.ops.payment.domain.PaymentMethod;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class CustomerThermalBillServiceTest {
    @Test
    void formatsAnEightyMillimetreBillFromServerOwnedTotals() {
        Order order = mock(Order.class);
        when(order.getOrderNumber()).thenReturn("IK-2026-1042");
        when(order.getPlacedAt()).thenReturn(Instant.parse("2026-08-26T12:30:00Z"));
        when(order.getOrderType()).thenReturn(OrderType.DINE_IN);
        when(order.getGuestFullName()).thenReturn("Guest Customer");
        when(order.getSubtotal()).thenReturn(new BigDecimal("40.0000"));
        when(order.getDiscountTotal()).thenReturn(new BigDecimal("2.0000"));
        when(order.getDeliveryFee()).thenReturn(BigDecimal.ZERO);
        when(order.getTaxTotal()).thenReturn(new BigDecimal("5.7000"));
        when(order.getGrandTotal()).thenReturn(new BigDecimal("43.7000"));
        when(order.getCurrency()).thenReturn("SAR");

        OrderItem first = mock(OrderItem.class);
        when(first.getQuantity()).thenReturn(2);
        when(first.getItemNameSnapshotEn()).thenReturn("Chicken Burger");
        when(first.getTotalPrice()).thenReturn(new BigDecimal("40.0000"));
        Payment payment = mock(Payment.class);
        when(payment.getMethod()).thenReturn(PaymentMethod.MADA);

        String payload = CustomerThermalBillService.payload(
                order, payment, List.of(first), "Luqma", "Abha Main Outlet");

        assertThat(payload)
                .contains("CUSTOMER BILL", "IK-2026-1042", "2 x Chicken Burger")
                .contains("Subtotal", "40.00 SAR")
                .contains("Discount", "-2.00 SAR")
                .contains("VAT", "5.70 SAR")
                .contains("TOTAL", "43.70 SAR")
                .contains("Payment", "MADA");
        assertThat(payload.lines())
                .allMatch(line -> line.length() <= CustomerThermalBillService.PAPER_COLUMNS);
        assertThat(payload).endsWith("\n\n\n");
    }

    @Test
    void stripsControlCharactersFromPrinterLines() {
        assertThat(CustomerThermalBillService.safe("safe\n\u001b@text"))
                .isEqualTo("safe @text");
    }
}
