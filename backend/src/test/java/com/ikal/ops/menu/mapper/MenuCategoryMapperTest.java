package com.ikal.ops.menu.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.menu.domain.MenuCategory;
import com.ikal.ops.menu.domain.MenuCategoryStatus;
import java.lang.reflect.Field;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class MenuCategoryMapperTest {

    private final MenuCategoryMapper mapper = Mappers.getMapper(MenuCategoryMapper.class);

    @Test
    void mapsHierarchicalCategory() throws Exception {
        UUID id = UUID.randomUUID();
        UUID menuId = UUID.randomUUID();
        UUID parentId = UUID.randomUUID();
        MenuCategory category = new MenuCategory(menuId, parentId, "Burgers", "البرغر", 2);
        setId(category, id);

        var response = mapper.toResponse(category);

        assertThat(response.id()).isEqualTo(id);
        assertThat(response.menuId()).isEqualTo(menuId);
        assertThat(response.parentCategoryId()).isEqualTo(parentId);
        assertThat(response.nameAr()).isEqualTo("البرغر");
        assertThat(response.sortOrder()).isEqualTo(2);
        assertThat(response.status()).isEqualTo(MenuCategoryStatus.ACTIVE);
    }

    private static void setId(MenuCategory category, UUID id) throws Exception {
        Field field = com.ikal.ops.common.domain.BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(category, id);
    }
}
