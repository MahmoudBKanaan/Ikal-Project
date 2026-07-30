package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.menu.domain.Modifier;
import com.ikal.ops.menu.domain.ModifierGroup;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ShababAddOnSupportTest {

    @Test
    void representsOptionalMultiSelectAddOnsWithBilingualPrices() {
        UUID groupId = UUID.randomUUID();
        ModifierGroup addOns = new ModifierGroup(
                UUID.randomUUID(),
                "Add-ons",
                "\u0625\u0636\u0627\u0641\u0627\u062a",
                false,
                0,
                3);
        Modifier extraSalad = new Modifier(
                groupId,
                "Extra salad",
                "\u0633\u0644\u0637\u0629 \u0625\u0636\u0627\u0641\u064a\u0629",
                new BigDecimal("5.0000"));
        Modifier extraMeat = new Modifier(
                groupId,
                "Extra meat",
                "\u0644\u062d\u0645 \u0625\u0636\u0627\u0641\u064a",
                new BigDecimal("20.0000"));

        assertThat(addOns.isRequired()).isFalse();
        assertThat(addOns.getMinSelections()).isZero();
        assertThat(addOns.getMaxSelections()).isEqualTo(3);
        assertThat(addOns.getNameAr()).isEqualTo("\u0625\u0636\u0627\u0641\u0627\u062a");
        assertThat(extraSalad.getModifierGroupId()).isEqualTo(groupId);
        assertThat(extraSalad.getPriceDelta()).isEqualByComparingTo("5.0000");
        assertThat(extraMeat.getNameAr()).isEqualTo("\u0644\u062d\u0645 \u0625\u0636\u0627\u0641\u064a");
        assertThat(extraMeat.getPriceDelta()).isEqualByComparingTo("20.0000");
    }

    @Test
    void productionModelRemainsBrandNeutral() throws Exception {
        String groupSource = Files.readString(Path.of(
                "src", "main", "java", "com", "ikal", "ops", "menu", "domain",
                "ModifierGroup.java"));
        String modifierSource = Files.readString(Path.of(
                "src", "main", "java", "com", "ikal", "ops", "menu", "domain",
                "Modifier.java"));
        String linkSource = Files.readString(Path.of(
                "src", "main", "java", "com", "ikal", "ops", "menu", "domain",
                "MenuItemModifierGroup.java"));

        assertThat(groupSource).doesNotContain("SHABAB").doesNotContain("SHabab");
        assertThat(modifierSource).doesNotContain("SHABAB").doesNotContain("SHabab");
        assertThat(linkSource).doesNotContain("SHABAB").doesNotContain("SHabab");
    }
}
