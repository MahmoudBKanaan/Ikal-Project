package com.ikal.ops.menu.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ModifierGroupTest {

    @Test
    void createsRequiredActiveBilingualGroup() {
        UUID brandId = UUID.randomUUID();
        ModifierGroup group = new ModifierGroup(
                brandId, "  Choose a size  ", "  \u0627\u062e\u062a\u0631 \u0627\u0644\u062d\u062c\u0645  ", true, 1, 1);

        assertThat(group.getBrandId()).isEqualTo(brandId);
        assertThat(group.getNameEn()).isEqualTo("Choose a size");
        assertThat(group.getNameAr()).isEqualTo("\u0627\u062e\u062a\u0631 \u0627\u0644\u062d\u062c\u0645");
        assertThat(group.isRequired()).isTrue();
        assertThat(group.getMinSelections()).isEqualTo(1);
        assertThat(group.getMaxSelections()).isEqualTo(1);
        assertThat(group.getStatus()).isEqualTo(ModifierGroupStatus.ACTIVE);
    }

    @Test
    void supportsRenamingRuleChangesAndDeactivation() {
        ModifierGroup group = new ModifierGroup(
                UUID.randomUUID(), "Sauces", "\u0627\u0644\u0635\u0644\u0635\u0627\u062a", false, 0, 3);

        group.rename("Premium sauces", "\u0635\u0644\u0635\u0627\u062a \u0645\u0645\u064a\u0632\u0629");
        group.updateSelectionRules(true, 1, 2);
        group.deactivate("temporarily unavailable");

        assertThat(group.getNameEn()).isEqualTo("Premium sauces");
        assertThat(group.isRequired()).isTrue();
        assertThat(group.getMinSelections()).isEqualTo(1);
        assertThat(group.getMaxSelections()).isEqualTo(2);
        assertThat(group.getStatus()).isEqualTo(ModifierGroupStatus.INACTIVE);
    }

    @Test
    void rejectsInvalidSelectionRules() {
        UUID brandId = UUID.randomUUID();

        assertThatThrownBy(() -> new ModifierGroup(brandId, "Size", "Size Arabic", true, 0, 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("required modifier groups must select at least one option");
        assertThatThrownBy(() -> new ModifierGroup(brandId, "Sauce", "Sauce Arabic", false, 2, 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("maxSelections must not be less than minSelections");
        assertThatThrownBy(() -> new ModifierGroup(brandId, "Sauce", "Sauce Arabic", false, -1, 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("minSelections must be non-negative");
    }
}
