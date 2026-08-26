package com.ikal.ops.menu.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.menu.domain.BranchAvailability;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class BranchAvailabilityMapperTest {
    private final BranchAvailabilityMapper mapper =
            Mappers.getMapper(BranchAvailabilityMapper.class);

    @Test
    void mapsAllSkbFieldsIncludingInheritedUpdatedAt() {
        UUID menuItemId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        BranchAvailability availability = new BranchAvailability(
                menuItemId,
                outletId,
                null,
                false,
                "Sold out",
                "\u0646\u0641\u062f \u0627\u0644\u0645\u062e\u0632\u0648\u0646");
        availability.markCreated(UUID.randomUUID());

        var response = mapper.toResponse(availability);

        assertThat(response.menuItemId()).isEqualTo(menuItemId);
        assertThat(response.outletId()).isEqualTo(outletId);
        assertThat(response.available()).isFalse();
        assertThat(response.unavailableReasonEn()).isEqualTo("Sold out");
        assertThat(response.unavailableReasonAr()).isEqualTo("\u0646\u0641\u062f \u0627\u0644\u0645\u062e\u0632\u0648\u0646");
        assertThat(response.updatedAt()).isNotNull();
    }
}
