package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.menu.domain.ItemSpecification;
import com.ikal.ops.menu.domain.ItemSpecificationOption;
import com.ikal.ops.menu.domain.SpecificationType;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ShababMeatTypeSupportTest {

    @Test
    void representsRequiredMeatChoicesWithBilingualOptions() {
        ItemSpecification meatType = new ItemSpecification(
                UUID.randomUUID(),
                "Meat type",
                "\u0646\u0648\u0639 \u0627\u0644\u0644\u062d\u0645",
                SpecificationType.MEAT_TYPE,
                true);
        ItemSpecificationOption chicken = new ItemSpecificationOption(
                UUID.randomUUID(),
                "Chicken",
                "\u062f\u062c\u0627\u062c",
                BigDecimal.ZERO,
                1,
                true);
        ItemSpecificationOption camel = new ItemSpecificationOption(
                UUID.randomUUID(),
                "Camel meat",
                "\u0644\u062d\u0645 \u062d\u0627\u0634\u064a",
                new BigDecimal("30.0000"),
                2,
                false);

        assertThat(meatType.getType()).isEqualTo(SpecificationType.MEAT_TYPE);
        assertThat(meatType.isRequired()).isTrue();
        assertThat(chicken.isDefaultOption()).isTrue();
        assertThat(camel.getNameAr()).isEqualTo("\u0644\u062d\u0645 \u062d\u0627\u0634\u064a");
        assertThat(camel.getPriceDelta()).isEqualByComparingTo("30.0000");
        assertThat(camel.getSortOrder()).isGreaterThan(chicken.getSortOrder());
    }

    @Test
    void productionModelRemainsBrandNeutral() throws Exception {
        String specificationSource = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src", "main", "java", "com", "ikal", "ops", "menu", "domain",
                "ItemSpecification.java"));
        String typeSource = java.nio.file.Files.readString(java.nio.file.Path.of(
                "src", "main", "java", "com", "ikal", "ops", "menu", "domain",
                "SpecificationType.java"));

        assertThat(specificationSource).doesNotContain("SHABAB").doesNotContain("SHabab");
        assertThat(typeSource).doesNotContain("SHABAB").doesNotContain("SHabab");
    }
}
