package com.ikal.ops.menu.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Table;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class BranchAvailabilityTest {

    @Test
    void createsAvailableRecordWithoutReasons() {
        UUID menuItemId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        BranchAvailability availability =
                new BranchAvailability(menuItemId, outletId, kitchenId, true, "ignored", "ignored");

        assertThat(availability.getMenuItemId()).isEqualTo(menuItemId);
        assertThat(availability.getOutletId()).isEqualTo(outletId);
        assertThat(availability.getKitchenId()).isEqualTo(kitchenId);
        assertThat(availability.isAvailable()).isTrue();
        assertThat(availability.getUnavailableReasonEn()).isNull();
        assertThat(availability.getUnavailableReasonAr()).isNull();
        assertThat(availability.appliesTo(menuItemId, outletId)).isTrue();
    }

    @Test
    void requiresBilingualReasonsWhenUnavailableAndClearsThemOnRecovery() {
        BranchAvailability availability = new BranchAvailability(
                UUID.randomUUID(),
                UUID.randomUUID(),
                null,
                false,
                "  Temporarily sold out  ",
                "  \u0646\u0641\u062f \u0645\u0624\u0642\u062a\u0627  ");

        assertThat(availability.isAvailable()).isFalse();
        assertThat(availability.getUnavailableReasonEn()).isEqualTo("Temporarily sold out");
        assertThat(availability.getUnavailableReasonAr()).isEqualTo("\u0646\u0641\u062f \u0645\u0624\u0642\u062a\u0627");

        UUID kitchenId = UUID.randomUUID();
        availability.markAvailable(kitchenId);
        assertThat(availability.isAvailable()).isTrue();
        assertThat(availability.getKitchenId()).isEqualTo(kitchenId);
        assertThat(availability.getUnavailableReasonEn()).isNull();
        assertThat(availability.getUnavailableReasonAr()).isNull();
    }

    @Test
    void rejectsMissingOwnershipOrIncompleteUnavailableReasons() {
        UUID id = UUID.randomUUID();

        assertThatThrownBy(() -> new BranchAvailability(null, id, id, true, null, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("menuItemId is required");
        assertThatThrownBy(() -> new BranchAvailability(id, null, id, true, null, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("outletId is required");
        assertThatThrownBy(() -> new BranchAvailability(id, id, null, false, "Sold out", " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("unavailableReasonAr is required");
    }

    @Test
    void declaresUniqueMenuItemAndOutletPair() {
        Table table = BranchAvailability.class.getAnnotation(Table.class);

        assertThat(table.uniqueConstraints()).singleElement().satisfies(constraint -> {
            assertThat(constraint.name()).isEqualTo("uq_branch_availabilities_item_outlet");
            assertThat(constraint.columnNames()).containsExactly("menu_item_id", "outlet_id");
        });
    }
}
