package com.ikal.ops.menu.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.menu.domain.ItemSpecification;
import com.ikal.ops.menu.domain.SpecificationType;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class ItemSpecificationMapperTest {
    private final ItemSpecificationMapper mapper =
            Mappers.getMapper(ItemSpecificationMapper.class);

    @Test
    void mapsAllSkbFields() {
        UUID menuItemId = UUID.randomUUID();
        ItemSpecification specification = new ItemSpecification(
                menuItemId,
                "Temperature",
                "\u062f\u0631\u062c\u0629 \u0627\u0644\u062d\u0631\u0627\u0631\u0629",
                SpecificationType.TEMPERATURE,
                false);

        var response = mapper.toResponse(specification);

        assertThat(response.menuItemId()).isEqualTo(menuItemId);
        assertThat(response.nameEn()).isEqualTo("Temperature");
        assertThat(response.nameAr()).isEqualTo("\u062f\u0631\u062c\u0629 \u0627\u0644\u062d\u0631\u0627\u0631\u0629");
        assertThat(response.type()).isEqualTo(SpecificationType.TEMPERATURE);
        assertThat(response.required()).isFalse();
    }
}
