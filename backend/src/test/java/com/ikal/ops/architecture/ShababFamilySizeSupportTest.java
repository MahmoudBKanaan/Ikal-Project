package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.menu.domain.ItemSpecification;
import com.ikal.ops.menu.domain.ItemSpecificationOption;
import com.ikal.ops.menu.domain.SpecificationType;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ShababFamilySizeSupportTest {

    @Test
    void representsFamilySizeAsOrdinarySpecificationData() {
        UUID menuItemId = UUID.randomUUID();
        ItemSpecification size = new ItemSpecification(
                menuItemId,
                "Serving size",
                "\u062d\u062c\u0645 \u0627\u0644\u0648\u062c\u0628\u0629",
                SpecificationType.SIZE,
                true);
        ItemSpecificationOption family = new ItemSpecificationOption(
                UUID.randomUUID(),
                "Family size",
                "\u062d\u062c\u0645 \u0639\u0627\u0626\u0644\u064a",
                new BigDecimal("75.0000"),
                2,
                false);

        assertThat(size.getMenuItemId()).isEqualTo(menuItemId);
        assertThat(size.getType()).isEqualTo(SpecificationType.SIZE);
        assertThat(size.isRequired()).isTrue();
        assertThat(family.getNameEn()).isEqualTo("Family size");
        assertThat(family.getNameAr()).isEqualTo("\u062d\u062c\u0645 \u0639\u0627\u0626\u0644\u064a");
        assertThat(family.getPriceDelta()).isEqualByComparingTo("75.0000");
    }

    @Test
    void productionTypesDoNotHardCodeShabab() throws Exception {
        String specificationTypes = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src", "main", "java", "com", "ikal", "ops", "menu", "domain",
                "SpecificationType.java"));
        String optionSource = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src", "main", "java", "com", "ikal", "ops", "menu", "domain",
                "ItemSpecificationOption.java"));

        assertThat(specificationTypes).doesNotContain("SHABAB").doesNotContain("SHabab");
        assertThat(optionSource).doesNotContain("SHABAB").doesNotContain("SHabab");
    }
}
