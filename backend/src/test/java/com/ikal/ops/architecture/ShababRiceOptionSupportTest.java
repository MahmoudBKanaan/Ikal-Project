package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.menu.domain.ItemSpecification;
import com.ikal.ops.menu.domain.ItemSpecificationOption;
import com.ikal.ops.menu.domain.SpecificationType;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ShababRiceOptionSupportTest {

    @Test
    void representsRequiredRiceChoicesWithBilingualOptions() {
        ItemSpecification riceType = new ItemSpecification(
                UUID.randomUUID(),
                "Rice type",
                "\u0646\u0648\u0639 \u0627\u0644\u0623\u0631\u0632",
                SpecificationType.RICE_TYPE,
                true);
        ItemSpecificationOption basmati = new ItemSpecificationOption(
                UUID.randomUUID(),
                "Basmati rice",
                "\u0623\u0631\u0632 \u0628\u0633\u0645\u062a\u064a",
                BigDecimal.ZERO,
                1,
                true);
        ItemSpecificationOption redRice = new ItemSpecificationOption(
                UUID.randomUUID(),
                "Red rice",
                "\u0623\u0631\u0632 \u0623\u062d\u0645\u0631",
                new BigDecimal("5.0000"),
                2,
                false);

        assertThat(riceType.getType()).isEqualTo(SpecificationType.RICE_TYPE);
        assertThat(riceType.isRequired()).isTrue();
        assertThat(basmati.isDefaultOption()).isTrue();
        assertThat(redRice.getNameAr()).isEqualTo("\u0623\u0631\u0632 \u0623\u062d\u0645\u0631");
        assertThat(redRice.getPriceDelta()).isEqualByComparingTo("5.0000");
        assertThat(redRice.getSortOrder()).isGreaterThan(basmati.getSortOrder());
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
