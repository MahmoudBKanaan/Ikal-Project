package com.ikal.ops.menu.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ItemSpecificationOptionTest {

    @Test
    void createsBilingualOrderedDefaultOption() {
        UUID specificationId = UUID.randomUUID();
        ItemSpecificationOption option = new ItemSpecificationOption(
                specificationId,
                "  Medium  ",
                "  \u0645\u062a\u0648\u0633\u0637  ",
                new BigDecimal("2.5"),
                1,
                true);

        assertThat(option.getSpecificationId()).isEqualTo(specificationId);
        assertThat(option.getNameEn()).isEqualTo("Medium");
        assertThat(option.getNameAr()).isEqualTo("\u0645\u062a\u0648\u0633\u0637");
        assertThat(option.getPriceDelta()).isEqualByComparingTo("2.5000");
        assertThat(option.getSortOrder()).isEqualTo(1);
        assertThat(option.isDefaultOption()).isTrue();
    }

    @Test
    void supportsSignedDeltaOrderingAndDefaultChanges() {
        ItemSpecificationOption option = new ItemSpecificationOption(
                UUID.randomUUID(),
                "Less sweet",
                "\u0623\u0642\u0644 \u062d\u0644\u0627\u0648\u0629",
                BigDecimal.ZERO,
                2,
                false);

        option.rename("No sugar", "\u0628\u062f\u0648\u0646 \u0633\u0643\u0631");
        option.changePriceDelta(new BigDecimal("-1.0000"));
        option.changeSortOrder(0);
        option.markDefault();

        assertThat(option.getNameEn()).isEqualTo("No sugar");
        assertThat(option.getPriceDelta()).isEqualByComparingTo("-1.0000");
        assertThat(option.getSortOrder()).isZero();
        assertThat(option.isDefaultOption()).isTrue();
        option.clearDefault();
        assertThat(option.isDefaultOption()).isFalse();
    }

    @Test
    void rejectsMissingOwnershipContentInvalidMoneyAndSortOrder() {
        UUID specificationId = UUID.randomUUID();

        assertThatThrownBy(() -> new ItemSpecificationOption(
                        null, "Medium", "Medium Arabic", BigDecimal.ZERO, 0, false))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("specificationId is required");
        assertThatThrownBy(() -> new ItemSpecificationOption(
                        specificationId, " ", "Medium Arabic", BigDecimal.ZERO, 0, false))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameEn is required");
        assertThatThrownBy(() -> new ItemSpecificationOption(
                        specificationId,
                        "Medium",
                        "Medium Arabic",
                        new BigDecimal("1.00001"),
                        0,
                        false))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at most 4 decimal places");
        assertThatThrownBy(() -> new ItemSpecificationOption(
                        specificationId, "Medium", "Medium Arabic", BigDecimal.ZERO, -1, false))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("sortOrder must be non-negative");
    }
}
