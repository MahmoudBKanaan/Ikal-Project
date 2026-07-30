package com.ikal.ops.menu.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.menu.domain.Menu;
import com.ikal.ops.menu.domain.MenuStatus;
import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class MenuMapperTest {

    private final MenuMapper mapper = Mappers.getMapper(MenuMapper.class);

    @Test
    void mapsMenuAndMenuLists() throws Exception {
        UUID id = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        Menu menu = new Menu(brandId, "Main Menu", "القائمة الرئيسية");
        setId(menu, id);

        var response = mapper.toResponse(menu);

        assertThat(response.id()).isEqualTo(id);
        assertThat(response.brandId()).isEqualTo(brandId);
        assertThat(response.nameAr()).isEqualTo("القائمة الرئيسية");
        assertThat(response.status()).isEqualTo(MenuStatus.ACTIVE);
        assertThat(mapper.toResponses(List.of(menu))).containsExactly(response);
    }

    private static void setId(Menu menu, UUID id) throws Exception {
        Field field = com.ikal.ops.common.domain.BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(menu, id);
    }
}
