package com.ikal.ops.menu.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ComboGroupTest {
    @Test
    void createsBilingualGroupAndUpdatesValidSelectionRules() {
        UUID menuItemId = UUID.randomUUID();
        ComboGroup group = new ComboGroup(
                menuItemId, " Side ", " طبق جانبي ", true, 1, 2, 0);

        assertThat(group.getMenuItemId()).isEqualTo(menuItemId);
        assertThat(group.getNameEn()).isEqualTo("Side");
        assertThat(group.getNameAr()).isEqualTo("طبق جانبي");
        assertThat(group.isRequired()).isTrue();
        assertThat(group.getMinSelections()).isEqualTo(1);
        assertThat(group.getMaxSelections()).isEqualTo(2);

        group.updateSelectionRules(false, 0, 3);
        assertThat(group.isRequired()).isFalse();
        assertThat(group.getMinSelections()).isZero();
        assertThat(group.getMaxSelections()).isEqualTo(3);
    }

    @Test
    void rejectsBlankNamesAndInvalidSelectionRanges() {
        UUID menuItemId = UUID.randomUUID();
        assertThatThrownBy(() -> new ComboGroup(
                menuItemId, " ", "مجموعة", false, 0, 1, 0))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("nameEn is required");
        assertThatThrownBy(() -> new ComboGroup(
                menuItemId, "Group", "مجموعة", true, 0, 1, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("required combo groups must select at least one choice");
        assertThatThrownBy(() -> new ComboGroup(
                menuItemId, "Group", "مجموعة", false, 2, 1, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("maxSelections must not be less than minSelections");
    }

    @Test
    void mapsBilingualFieldsAndImmutableMenuItemReference() throws Exception {
        assertThat(ComboGroup.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(ComboGroup.class.getAnnotation(Table.class).name()).isEqualTo("combo_groups");
        Column item = ComboGroup.class.getDeclaredField("menuItemId").getAnnotation(Column.class);
        assertThat(item.name()).isEqualTo("menu_item_id");
        assertThat(item.nullable()).isFalse();
        assertThat(item.updatable()).isFalse();
        assertThat(ComboGroup.class.getDeclaredField("nameEn").getAnnotation(Column.class).name())
                .isEqualTo("name_en");
        assertThat(ComboGroup.class.getDeclaredField("nameAr").getAnnotation(Column.class).name())
                .isEqualTo("name_ar");
    }
}
