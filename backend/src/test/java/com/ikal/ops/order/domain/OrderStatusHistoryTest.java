package com.ikal.ops.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Immutable;
import org.junit.jupiter.api.Test;

class OrderStatusHistoryTest {
    @Test
    void capturesImmutableTransitionWithArabicReasonAndOptionalActor() {
        UUID order=UUID.randomUUID(); Instant changed=Instant.parse("2026-07-14T10:00:00Z");
        OrderStatusHistory history=new OrderStatusHistory(order,OrderStatus.PLACED,
                OrderStatus.CANCELLED,null,"إلغاء بطلب العميل",changed);
        assertThat(history.getOrderId()).isEqualTo(order);
        assertThat(history.getFromStatus()).isEqualTo(OrderStatus.PLACED);
        assertThat(history.getToStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(history.getChangedBy()).isNull();
        assertThat(history.getReason()).isEqualTo("إلغاء بطلب العميل");
        assertThat(history.getChangedAt()).isEqualTo(changed);
    }

    @Test
    void rejectsNoOpTransitionAndUnsafeReason() {
        assertThatThrownBy(() -> history(OrderStatus.PLACED,OrderStatus.PLACED,"reason"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("status transition must change status");
        assertThatThrownBy(() -> history(OrderStatus.PLACED,OrderStatus.CANCELLED,"<script>x</script>"))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("reason is invalid");
    }

    @Test
    void blocksAllInheritedMutationOperations() {
        OrderStatusHistory history=history(OrderStatus.PLACED,OrderStatus.ACCEPTED,null);
        assertThatThrownBy(() -> history.markUpdated(UUID.randomUUID())).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> history.markDeleted(UUID.randomUUID())).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> history.restore(UUID.randomUUID())).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void entityAndEveryBusinessFieldArePersistenceImmutable() throws Exception {
        assertThat(OrderStatusHistory.class.getAnnotation(Immutable.class)).isNotNull();
        for(String field:new String[]{"orderId","fromStatus","toStatus","changedBy","reason","changedAt"}){
            assertThat(OrderStatusHistory.class.getDeclaredField(field).getAnnotation(Column.class).updatable()).isFalse();
        }
    }

    private static OrderStatusHistory history(OrderStatus from,OrderStatus to,String reason){
        return new OrderStatusHistory(UUID.randomUUID(),from,to,UUID.randomUUID(),reason,Instant.now());
    }
}
