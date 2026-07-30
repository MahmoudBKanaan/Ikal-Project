package com.ikal.ops.menu.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Table;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class MenuItemModifierGroupTest {

    @Test
    void createsAndReordersExplicitAssociation() {
        UUID menuItemId = UUID.randomUUID();
        UUID modifierGroupId = UUID.randomUUID();
        MenuItemModifierGroup link = new MenuItemModifierGroup(menuItemId, modifierGroupId, 2);

        assertThat(link.getMenuItemId()).isEqualTo(menuItemId);
        assertThat(link.getModifierGroupId()).isEqualTo(modifierGroupId);
        assertThat(link.getSortOrder()).isEqualTo(2);

        link.changeSortOrder(0);
        assertThat(link.getSortOrder()).isZero();
    }

    @Test
    void rejectsMissingOwnershipAndInvalidSortOrder() {
        UUID id = UUID.randomUUID();

        assertThatThrownBy(() -> new MenuItemModifierGroup(null, id, 0))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("menuItemId is required");
        assertThatThrownBy(() -> new MenuItemModifierGroup(id, null, 0))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("modifierGroupId is required");
        assertThatThrownBy(() -> new MenuItemModifierGroup(id, id, -1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("sortOrder must be non-negative");
    }

    @Test
    void declaresUniqueMenuItemAndModifierGroupPair() {
        Table table = MenuItemModifierGroup.class.getAnnotation(Table.class);

        assertThat(table.name()).isEqualTo("menu_item_modifier_groups");
        assertThat(table.uniqueConstraints()).singleElement().satisfies(constraint -> {
            assertThat(constraint.name()).isEqualTo("uq_menu_item_modifier_groups_item_group");
            assertThat(constraint.columnNames())
                    .containsExactly("menu_item_id", "modifier_group_id");
        });
    }
}
