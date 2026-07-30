package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.menu.domain.ComboChoice;
import com.ikal.ops.menu.domain.ComboGroup;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CheesyPalComboReadySupportTest {
    private static final Path MIGRATION = Path.of(
            "src", "main", "resources", "db", "migration",
            "V86__create_combo_groups_and_choices.sql");

    @Test
    void representsOrderedBilingualComboSlotsAndComponentChoices() {
        UUID comboItemId = UUID.randomUUID();
        UUID groupId = UUID.randomUUID();
        UUID friesItemId = UUID.randomUUID();
        UUID saladItemId = UUID.randomUUID();
        ComboGroup sideChoice = new ComboGroup(
                comboItemId,
                "Choose a side",
                "\u0627\u062e\u062a\u0631 \u0637\u0628\u0642\u0627\u064b \u062c\u0627\u0646\u0628\u064a\u0627\u064b",
                true,
                1,
                1,
                1);
        ComboChoice fries = new ComboChoice(
                groupId, friesItemId, 1, BigDecimal.ZERO, 1, true);
        ComboChoice salad = new ComboChoice(
                groupId, saladItemId, 1, new BigDecimal("2.0000"), 2, false);

        assertThat(sideChoice.getMenuItemId()).isEqualTo(comboItemId);
        assertThat(sideChoice.getNameAr())
                .isEqualTo("\u0627\u062e\u062a\u0631 \u0637\u0628\u0642\u0627\u064b \u062c\u0627\u0646\u0628\u064a\u0627\u064b");
        assertThat(sideChoice.isRequired()).isTrue();
        assertThat(sideChoice.getMinSelections()).isOne();
        assertThat(sideChoice.getMaxSelections()).isOne();
        assertThat(fries.getComponentMenuItemId()).isEqualTo(friesItemId);
        assertThat(fries.isDefaultChoice()).isTrue();
        assertThat(salad.getPriceDelta()).isEqualByComparingTo("2.0000");
        assertThat(salad.getSortOrder()).isGreaterThan(fries.getSortOrder());
    }

    @Test
    void rejectsInvalidComboSelectionRulesAndQuantities() {
        UUID id = UUID.randomUUID();

        assertThatThrownBy(() -> new ComboGroup(id, "Side", "\u0637\u0628\u0642 \u062c\u0627\u0646\u0628\u064a", true, 0, 1, 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("select at least one");
        assertThatThrownBy(() -> new ComboChoice(
                        id, UUID.randomUUID(), 0, BigDecimal.ZERO, 1, false))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("quantity must be positive");
    }

    @Test
    void migrationCreatesNormalizedComboStructureWithDatabaseConstraints() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("CREATE TABLE combo_groups")
                .contains("menu_item_id UUID NOT NULL REFERENCES menu_items(id)")
                .contains("CREATE TABLE combo_choices")
                .contains("component_menu_item_id UUID NOT NULL REFERENCES menu_items(id)")
                .contains("price_delta NUMERIC(19, 4) NOT NULL")
                .contains("ck_combo_choices_quantity_positive")
                .contains("uq_combo_choices_group_component");
    }

    @Test
    void productionComboModelRemainsBrandNeutral() throws Exception {
        String groupSource = Files.readString(Path.of(
                "src", "main", "java", "com", "ikal", "ops", "menu", "domain",
                "ComboGroup.java"));
        String choiceSource = Files.readString(Path.of(
                "src", "main", "java", "com", "ikal", "ops", "menu", "domain",
                "ComboChoice.java"));

        assertThat(groupSource).doesNotContain("CHEESYPAL").doesNotContain("CheesyPal");
        assertThat(choiceSource).doesNotContain("CHEESYPAL").doesNotContain("CheesyPal");
    }
}
