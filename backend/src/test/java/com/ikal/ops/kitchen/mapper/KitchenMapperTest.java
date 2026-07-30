package com.ikal.ops.kitchen.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.kitchen.domain.BrandKitchen;
import com.ikal.ops.kitchen.domain.Kitchen;
import com.ikal.ops.kitchen.domain.KitchenType;
import com.ikal.ops.kitchen.dto.BrandKitchenResponse;
import com.ikal.ops.kitchen.dto.KitchenResponse;
import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

@Tag("unit")
class KitchenMapperTest {

    private final KitchenMapper mapper = Mappers.getMapper(KitchenMapper.class);

    @Test
    void mapsKitchenAndBrandKitchenToResponses() throws Exception {
        Kitchen kitchen = new Kitchen(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Main",
                "رئيسي",
                KitchenType.BRAND_KITCHEN);
        setId(kitchen, UUID.randomUUID());
        BrandKitchen link = new BrandKitchen(UUID.randomUUID(), kitchen.getId());
        setId(link, UUID.randomUUID());

        KitchenResponse kitchenResponse = mapper.toResponse(kitchen);
        BrandKitchenResponse linkResponse = mapper.toBrandKitchenResponse(link);

        assertThat(kitchenResponse.nameEn()).isEqualTo("Main");
        assertThat(mapper.toResponses(List.of(kitchen))).containsExactly(kitchenResponse);
        assertThat(linkResponse.kitchenId()).isEqualTo(kitchen.getId());
        assertThat(mapper.toBrandKitchenResponses(List.of(link))).containsExactly(linkResponse);
    }

    private static void setId(Object entity, UUID id) throws Exception {
        Field field = com.ikal.ops.common.domain.BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
