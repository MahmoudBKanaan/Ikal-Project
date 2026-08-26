package com.ikal.ops.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class OrderTest {
    @Test
    void createsScopedDraftWithAuthoritativeTotalsAndArabicNote() {
        Order order=order(OrderType.PLATFORM_DELIVERY,"  بدون بصل  ");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.DRAFT);
        assertThat(order.getGrandTotal()).isEqualByComparingTo("105.00");
        assertThat(order.getCurrency()).isEqualTo("SAR");
        assertThat(order.getCustomerNote()).isEqualTo("  بدون بصل  ");
        assertThat(order.getPlacedAt()).isNull();
    }

    @Test
    void followsDeliveryLifecycleAndRefundFlow() {
        Order order=order(OrderType.DELIVERY,null);
        Instant placed=Instant.parse("2026-07-14T10:00:00Z");
        order.place(placed); order.accept(); order.sendToKitchen(); order.markPreparing();
        order.markReady(); order.markOutForDelivery(); order.complete(); order.requestRefund();
        order.rejectRefundRequest();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
        order.requestRefund();
        order.markRefunded();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.REFUNDED);
        assertThat(order.getPlacedAt()).isEqualTo(placed);
    }

    @Test
    void rejectsSkippedTransitionsAndDeliveryCompletionBeforeDispatch() {
        Order order=order(OrderType.DELIVERY,null);
        assertThatThrownBy(order::accept).isInstanceOf(IllegalStateException.class);
        order.place(Instant.now()); order.accept(); order.sendToKitchen(); order.markPreparing(); order.markReady();
        assertThatThrownBy(order::complete).isInstanceOf(IllegalStateException.class)
                .hasMessage("delivery order must be out for delivery");
    }

    @Test
    void validatesAndAtomicallyRepricesServerTotalsOnlyWhileDraft() {
        Order order=order(OrderType.PICKUP,null);
        assertThatThrownBy(() -> order.reprice(new BigDecimal("100"),new BigDecimal("10"),
                BigDecimal.ZERO,new BigDecimal("15"),new BigDecimal("999")))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("grandTotal is inconsistent");
        assertThat(order.getGrandTotal()).isEqualByComparingTo("105");
        order.place(Instant.now());
        assertThatThrownBy(() -> order.reprice(BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,
                BigDecimal.ZERO,BigDecimal.ZERO)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsUnsafeNoteAndInvalidMoney() {
        assertThatThrownBy(() -> order(OrderType.PICKUP,"<script>x</script>"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("customerNote is invalid");
        assertThatThrownBy(() -> new Order(UUID.randomUUID(),null,UUID.randomUUID(),UUID.randomUUID(),
                UUID.randomUUID(),null,UUID.randomUUID(),OrderType.PICKUP,new BigDecimal("10"),
                new BigDecimal("11"),BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,"SAR",null))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("discountTotal exceeds subtotal");
    }

    @Test
    void mapsToOrdersTableAndUniversalScopedBase() {
        assertThat(Order.class.getSuperclass()).isEqualTo(IkalScopedEntity.class);
        assertThat(Order.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(Order.class.getAnnotation(Table.class).name()).isEqualTo("orders");
    }

    private static Order order(OrderType type,String note) {
        return new Order(UUID.randomUUID(),null,UUID.randomUUID(),UUID.randomUUID(),UUID.randomUUID(),
                null,UUID.randomUUID(),type,new BigDecimal("100.00"),new BigDecimal("10.00"),
                new BigDecimal("0.00"),new BigDecimal("15.00"),new BigDecimal("105.00"),"sar",note);
    }
}
