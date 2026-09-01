package com.ikal.ops.order.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.payment.domain.PaymentMethod;
import org.junit.jupiter.api.Test;

class DefaultCashierOrderPaymentMethodTest {
    @Test
    void acceptsOnlyCashAndMadaForCashierOrders() {
        assertThatCode(() -> DefaultCashierOrderService.requirePaymentMethod(PaymentMethod.CASH))
                .doesNotThrowAnyException();
        assertThatCode(() -> DefaultCashierOrderService.requirePaymentMethod(PaymentMethod.MADA))
                .doesNotThrowAnyException();
        assertThatThrownBy(
                () -> DefaultCashierOrderService.requirePaymentMethod(PaymentMethod.CARD))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("paymentMethod is unavailable for cashier orders");
    }
}
