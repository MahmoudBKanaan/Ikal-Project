package com.ikal.ops.menu.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.menu.domain.ItemSpecificationOption;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class ItemSpecificationOptionMapperTest {
    private final ItemSpecificationOptionMapper mapper =
            Mappers.getMapper(ItemSpecificationOptionMapper.class);

    @Test
    void mapsAllSkbFields() {
        UUID specificationId = UUID.randomUUID();
        ItemSpecificationOption option = new ItemSpecificationOption(
                specificationId,
                "Large",
                "\u0643\u0628\u064a\u0631",
                new BigDecimal("4.0000"),
                3,
                false);

        var response = mapper.toResponse(option);

        assertThat(response.specificationId()).isEqualTo(specificationId);
        assertThat(response.nameEn()).isEqualTo("Large");
        assertThat(response.nameAr()).isEqualTo("\u0643\u0628\u064a\u0631");
        assertThat(response.priceDelta()).isEqualByComparingTo("4.0000");
        assertThat(response.sortOrder()).isEqualTo(3);
        assertThat(response.defaultOption()).isFalse();
    }
}
