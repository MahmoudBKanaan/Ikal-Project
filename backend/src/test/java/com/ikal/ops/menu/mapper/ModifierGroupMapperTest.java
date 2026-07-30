package com.ikal.ops.menu.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.menu.domain.ModifierGroup;
import com.ikal.ops.menu.domain.ModifierGroupStatus;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class ModifierGroupMapperTest {
    private final ModifierGroupMapper mapper = Mappers.getMapper(ModifierGroupMapper.class);

    @Test
    void mapsAllSkbFields() {
        UUID brandId = UUID.randomUUID();
        ModifierGroup group = new ModifierGroup(
                brandId, "Add cheese", "\u0625\u0636\u0627\u0641\u0629 \u0627\u0644\u062c\u0628\u0646", false, 0, 2);

        var response = mapper.toResponse(group);

        assertThat(response.brandId()).isEqualTo(brandId);
        assertThat(response.nameEn()).isEqualTo("Add cheese");
        assertThat(response.nameAr()).isEqualTo("\u0625\u0636\u0627\u0641\u0629 \u0627\u0644\u062c\u0628\u0646");
        assertThat(response.required()).isFalse();
        assertThat(response.minSelections()).isZero();
        assertThat(response.maxSelections()).isEqualTo(2);
        assertThat(response.status()).isEqualTo(ModifierGroupStatus.ACTIVE);
    }
}
