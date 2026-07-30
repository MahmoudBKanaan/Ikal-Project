package com.ikal.ops.menu.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.menu.domain.Modifier;
import com.ikal.ops.menu.domain.ModifierStatus;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class ModifierMapperTest {
    private final ModifierMapper mapper = Mappers.getMapper(ModifierMapper.class);

    @Test
    void mapsAllSkbFields() {
        UUID groupId = UUID.randomUUID();
        Modifier modifier = new Modifier(
                groupId,
                "Spicy sauce",
                "\u0635\u0644\u0635\u0629 \u062d\u0627\u0631\u0629",
                new BigDecimal("1.2500"));

        var response = mapper.toResponse(modifier);

        assertThat(response.modifierGroupId()).isEqualTo(groupId);
        assertThat(response.nameEn()).isEqualTo("Spicy sauce");
        assertThat(response.nameAr()).isEqualTo("\u0635\u0644\u0635\u0629 \u062d\u0627\u0631\u0629");
        assertThat(response.priceDelta()).isEqualByComparingTo("1.2500");
        assertThat(response.status()).isEqualTo(ModifierStatus.ACTIVE);
    }
}
