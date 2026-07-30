package com.ikal.ops.menu.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ComboChoiceTest {
    @Test
    void createsImmutableOrderedChoiceWithSignedPriceDelta() {
        UUID groupId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        ComboChoice choice = new ComboChoice(
                groupId, itemId, 2, new BigDecimal("-1.2500"), 0, true);

        assertThat(choice.getComboGroupId()).isEqualTo(groupId);
        assertThat(choice.getComponentMenuItemId()).isEqualTo(itemId);
        assertThat(choice.getQuantity()).isEqualTo(2);
        assertThat(choice.getPriceDelta()).isEqualByComparingTo("-1.2500");
        assertThat(choice.getSortOrder()).isZero();
        assertThat(choice.isDefaultChoice()).isTrue();
    }

    @Test
    void rejectsInvalidQuantitySortOrderAndMoneyScale() {
        UUID groupId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();

        assertThatThrownBy(() -> new ComboChoice(
                groupId, itemId, 0, BigDecimal.ZERO, 0, false))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("quantity must be positive");
        assertThatThrownBy(() -> new ComboChoice(
                groupId, itemId, 1, BigDecimal.ZERO, -1, false))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("sortOrder must be non-negative");
        assertThatThrownBy(() -> new ComboChoice(
                groupId, itemId, 1, new BigDecimal("1.00001"), 0, false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void mapsToComboChoiceTableWithImmutableReferences() throws Exception {
        assertThat(ComboChoice.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(ComboChoice.class.getAnnotation(Table.class).name()).isEqualTo("combo_choices");
        assertColumn("comboGroupId", "combo_group_id", false);
        assertColumn("componentMenuItemId", "component_menu_item_id", false);
        Column price = ComboChoice.class.getDeclaredField("priceDelta").getAnnotation(Column.class);
        assertThat(price.precision()).isEqualTo(19);
        assertThat(price.scale()).isEqualTo(4);
    }

    private static void assertColumn(String field, String name, boolean updatable)
            throws Exception {
        Column column = ComboChoice.class.getDeclaredField(field).getAnnotation(Column.class);
        assertThat(column.name()).isEqualTo(name);
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isEqualTo(updatable);
    }
}
