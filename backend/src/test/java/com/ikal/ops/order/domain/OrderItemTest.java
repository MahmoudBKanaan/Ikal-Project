package com.ikal.ops.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class OrderItemTest {
    @Test
    void capturesBilingualImmutableSnapshotAndCalculatesTotal() {
        UUID order=UUID.randomUUID(), menuItem=UUID.randomUUID();
        OrderItem item=new OrderItem(order,menuItem,null," Cheese Burger "," برجر بالجبن ",
                3,new BigDecimal("12.5000"));
        assertThat(item.getOrderId()).isEqualTo(order);
        assertThat(item.getMenuItemId()).isEqualTo(menuItem);
        assertThat(item.getProductId()).isNull();
        assertThat(item.getItemNameSnapshotEn()).isEqualTo("Cheese Burger");
        assertThat(item.getItemNameSnapshotAr()).isEqualTo("برجر بالجبن");
        assertThat(item.getTotalPrice()).isEqualByComparingTo("37.5000");
        assertThat(item.getStatus()).isEqualTo(OrderItemStatus.PENDING);
    }

    @Test
    void followsControlledPreparationLifecycle() {
        OrderItem item=item();
        item.confirm(); item.markPreparing(); item.markReady(); item.complete();
        assertThat(item.getStatus()).isEqualTo(OrderItemStatus.COMPLETED);
        assertThatThrownBy(item::cancel).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void allowsCancellationOnlyBeforePreparation() {
        OrderItem pending=item(); pending.cancel();
        assertThat(pending.getStatus()).isEqualTo(OrderItemStatus.CANCELLED);
        OrderItem confirmed=item(); confirmed.confirm(); confirmed.cancel();
        assertThat(confirmed.getStatus()).isEqualTo(OrderItemStatus.CANCELLED);
        OrderItem preparing=item(); preparing.confirm(); preparing.markPreparing();
        assertThatThrownBy(preparing::cancel).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsInvalidQuantityMoneyAndUnsafeSnapshots() {
        assertThatThrownBy(() -> new OrderItem(UUID.randomUUID(),UUID.randomUUID(),null,"Name","اسم",0,
                BigDecimal.ONE)).isInstanceOf(IllegalArgumentException.class).hasMessage("quantity is invalid");
        assertThatThrownBy(() -> new OrderItem(UUID.randomUUID(),UUID.randomUUID(),null,"Name","اسم",1,
                new BigDecimal("-1"))).isInstanceOf(IllegalArgumentException.class).hasMessage("unitPrice is invalid");
        assertThatThrownBy(() -> new OrderItem(UUID.randomUUID(),UUID.randomUUID(),null,"<script>x</script>",
                "اسم",1,BigDecimal.ONE)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("itemNameSnapshotEn is invalid");
    }

    @Test
    void mapsSnapshotColumnsAsNonUpdatable() throws Exception {
        assertThat(OrderItem.class.getSuperclass()).isEqualTo(BaseEntity.class);
        assertThat(OrderItem.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(OrderItem.class.getAnnotation(Table.class).name()).isEqualTo("order_items");
        for(String field:new String[]{"orderId","menuItemId","productId","itemNameSnapshotEn",
                "itemNameSnapshotAr","quantity","unitPrice","totalPrice"}) {
            assertThat(OrderItem.class.getDeclaredField(field).getAnnotation(Column.class).updatable()).isFalse();
        }
    }

    private static OrderItem item() {
        return new OrderItem(UUID.randomUUID(),UUID.randomUUID(),UUID.randomUUID(),"Item","صنف",2,
                new BigDecimal("10.00"));
    }
}
