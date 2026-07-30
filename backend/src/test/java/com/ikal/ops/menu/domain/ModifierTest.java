package com.ikal.ops.menu.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ModifierTest {

    @Test
    void createsActiveBilingualModifierWithNormalizedDelta() {
        UUID groupId = UUID.randomUUID();
        Modifier modifier = new Modifier(
                groupId,
                "  Extra cheese  ",
                "  \u062c\u0628\u0646 \u0625\u0636\u0627\u0641\u064a  ",
                new BigDecimal("3.5"));

        assertThat(modifier.getModifierGroupId()).isEqualTo(groupId);
        assertThat(modifier.getNameEn()).isEqualTo("Extra cheese");
        assertThat(modifier.getNameAr()).isEqualTo("\u062c\u0628\u0646 \u0625\u0636\u0627\u0641\u064a");
        assertThat(modifier.getPriceDelta()).isEqualByComparingTo("3.5000");
        assertThat(modifier.getStatus()).isEqualTo(ModifierStatus.ACTIVE);
    }

    @Test
    void supportsSignedPriceDeltaAndLifecycleChanges() {
        Modifier modifier = new Modifier(
                UUID.randomUUID(), "No side", "\u0628\u062f\u0648\u0646 \u0625\u0636\u0627\u0641\u0629", BigDecimal.ZERO);

        modifier.rename("Remove side", "\u0625\u0644\u063a\u0627\u0621 \u0627\u0644\u0625\u0636\u0627\u0641\u0629");
        modifier.changePriceDelta(new BigDecimal("-2.0000"));
        modifier.deactivate("not currently available");

        assertThat(modifier.getPriceDelta()).isEqualByComparingTo("-2.0000");
        assertThat(modifier.getStatus()).isEqualTo(ModifierStatus.INACTIVE);
    }

    @Test
    void rejectsMissingOwnershipContentAndInvalidMoneyScale() {
        UUID groupId = UUID.randomUUID();

        assertThatThrownBy(() -> new Modifier(null, "Option", "Option Arabic", BigDecimal.ZERO))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("modifierGroupId is required");
        assertThatThrownBy(() -> new Modifier(groupId, " ", "Option Arabic", BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameEn is required");
        assertThatThrownBy(() -> new Modifier(
                        groupId, "Option", "Option Arabic", new BigDecimal("1.00001")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at most 4 decimal places");
    }
}
