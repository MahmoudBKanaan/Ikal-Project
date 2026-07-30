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
class OrderItemModifierTest {
    @Test
    void capturesImmutableBilingualModifierAndPriceSnapshot() {
        UUID item=UUID.randomUUID(), modifier=UUID.randomUUID();
        OrderItemModifier snapshot=new OrderItemModifier(item,modifier," Extra Cheese ",
                " جبنة إضافية ",new BigDecimal("2.5000"));

        assertThat(snapshot.getOrderItemId()).isEqualTo(item);
        assertThat(snapshot.getModifierId()).isEqualTo(modifier);
        assertThat(snapshot.getModifierNameSnapshotEn()).isEqualTo("Extra Cheese");
        assertThat(snapshot.getModifierNameSnapshotAr()).isEqualTo("جبنة إضافية");
        assertThat(snapshot.getPriceDeltaSnapshot()).isEqualByComparingTo("2.5000");
    }

    @Test
    void acceptsFreeModifierButRejectsNegativeOrOverPrecisionPrice() {
        assertThat(new OrderItemModifier(UUID.randomUUID(),UUID.randomUUID(),"Sauce","صلصة",
                BigDecimal.ZERO).getPriceDeltaSnapshot()).isZero();
        assertThatThrownBy(() -> modifier(new BigDecimal("-0.01")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("priceDeltaSnapshot is invalid");
        assertThatThrownBy(() -> modifier(new BigDecimal("1.00001")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("priceDeltaSnapshot is invalid");
    }

    @Test
    void rejectsBlankUnsafeAndControlCharacterSnapshots() {
        assertThatThrownBy(() -> new OrderItemModifier(UUID.randomUUID(),UUID.randomUUID()," ","اسم",
                BigDecimal.ONE)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("modifierNameSnapshotEn is required");
        assertThatThrownBy(() -> new OrderItemModifier(UUID.randomUUID(),UUID.randomUUID(),"Name",
                "<script>x</script>",BigDecimal.ONE)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("modifierNameSnapshotAr is invalid");
    }

    @Test
    void mapsAllSnapshotFieldsAsNonUpdatable() throws Exception {
        assertThat(OrderItemModifier.class.getSuperclass()).isEqualTo(BaseEntity.class);
        assertThat(OrderItemModifier.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(OrderItemModifier.class.getAnnotation(Table.class).name())
                .isEqualTo("order_item_modifiers");
        for(String field:new String[]{"orderItemId","modifierId","modifierNameSnapshotEn",
                "modifierNameSnapshotAr","priceDeltaSnapshot"}) {
            assertThat(OrderItemModifier.class.getDeclaredField(field).getAnnotation(Column.class)
                    .updatable()).isFalse();
        }
    }

    private static OrderItemModifier modifier(BigDecimal price) {
        return new OrderItemModifier(UUID.randomUUID(),UUID.randomUUID(),"Modifier","إضافة",price);
    }
}
