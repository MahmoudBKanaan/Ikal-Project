package com.ikal.ops.menu.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SpecificationGroupTest {

    @Test
    void enforcesRequiredMinimumAndSelectionBounds() {
        assertThatThrownBy(() -> new SpecificationGroup(
                UUID.randomUUID(), "Size", "الحجم", true, 0, 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("minimum");
        assertThatThrownBy(() -> new SpecificationGroup(
                UUID.randomUUID(), "Size", "الحجم", false, 2, 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("maxSelections");
    }

    @Test
    void optionPersistsExactDeltaDefaultOrderAndAvailability() {
        SpecificationGroupOption option = new SpecificationGroupOption(
                UUID.randomUUID(), "Large", "كبير", new BigDecimal("3.2500"), 4, true);

        assertThat(option.getPriceDelta()).isEqualByComparingTo("3.2500");
        assertThat(option.getSortOrder()).isEqualTo(4);
        assertThat(option.isDefaultOption()).isTrue();
        assertThat(option.getStatus()).isEqualTo(SpecificationGroupStatus.ACTIVE);

        option.deactivate();
        option.clearDefault();
        assertThat(option.getStatus()).isEqualTo(SpecificationGroupStatus.INACTIVE);
        assertThat(option.isDefaultOption()).isFalse();
    }
}
