package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.menu.domain.Modifier;
import com.ikal.ops.menu.domain.ModifierGroup;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CheesyPalModifierSupportTest {

    @Test
    void representsRequiredBilingualModifierChoicesWithPriceDeltas() {
        UUID groupId = UUID.randomUUID();
        ModifierGroup cheeseChoice = new ModifierGroup(
                UUID.randomUUID(),
                "Choose your cheese",
                "\u0627\u062e\u062a\u0631 \u0646\u0648\u0639 \u0627\u0644\u062c\u0628\u0646",
                true,
                1,
                1);
        Modifier cheddar = new Modifier(
                groupId, "Cheddar", "\u0634\u064a\u062f\u0631", BigDecimal.ZERO);
        Modifier swiss = new Modifier(
                groupId,
                "Swiss cheese",
                "\u062c\u0628\u0646 \u0633\u0648\u064a\u0633\u0631\u064a",
                new BigDecimal("3.0000"));

        assertThat(cheeseChoice.isRequired()).isTrue();
        assertThat(cheeseChoice.getMinSelections()).isOne();
        assertThat(cheeseChoice.getMaxSelections()).isOne();
        assertThat(cheeseChoice.getNameAr())
                .isEqualTo("\u0627\u062e\u062a\u0631 \u0646\u0648\u0639 \u0627\u0644\u062c\u0628\u0646");
        assertThat(cheddar.getPriceDelta()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(swiss.getModifierGroupId()).isEqualTo(groupId);
        assertThat(swiss.getNameAr()).isEqualTo("\u062c\u0628\u0646 \u0633\u0648\u064a\u0633\u0631\u064a");
        assertThat(swiss.getPriceDelta()).isEqualByComparingTo("3.0000");
    }

    @Test
    void productionModifierModelRemainsBrandNeutral() throws Exception {
        String groupSource = Files.readString(Path.of(
                "src", "main", "java", "com", "ikal", "ops", "menu", "domain",
                "ModifierGroup.java"));
        String modifierSource = Files.readString(Path.of(
                "src", "main", "java", "com", "ikal", "ops", "menu", "domain",
                "Modifier.java"));
        String linkSource = Files.readString(Path.of(
                "src", "main", "java", "com", "ikal", "ops", "menu", "domain",
                "MenuItemModifierGroup.java"));

        assertThat(groupSource).doesNotContain("CHEESYPAL").doesNotContain("CheesyPal");
        assertThat(modifierSource).doesNotContain("CHEESYPAL").doesNotContain("CheesyPal");
        assertThat(linkSource).doesNotContain("CHEESYPAL").doesNotContain("CheesyPal");
    }
}
