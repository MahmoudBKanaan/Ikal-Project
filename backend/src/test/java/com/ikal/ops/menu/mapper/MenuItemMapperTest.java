package com.ikal.ops.menu.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.menu.domain.KitchenStationType;
import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.domain.MenuItemStatus;
import java.lang.reflect.Field;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class MenuItemMapperTest {
    private final MenuItemMapper mapper = Mappers.getMapper(MenuItemMapper.class);

    @Test
    void mapsFullMenuItemResponse() throws Exception {
        UUID id = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID menuId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        MenuItem item = new MenuItem(
                companyId, brandId, menuId, categoryId, null,
                "Burger", "برغر", "Beef burger", "برغر لحم", "menu/burger.webp", 10,
                KitchenStationType.GRILL);
        setId(item, id);

        var response = mapper.toResponse(item);

        assertThat(response.id()).isEqualTo(id);
        assertThat(response.ikalCompanyId()).isEqualTo(companyId);
        assertThat(response.brandId()).isEqualTo(brandId);
        assertThat(response.menuId()).isEqualTo(menuId);
        assertThat(response.menuCategoryId()).isEqualTo(categoryId);
        assertThat(response.displayNameAr()).isEqualTo("برغر");
        assertThat(response.preparationStation()).isEqualTo(KitchenStationType.GRILL);
        assertThat(response.status()).isEqualTo(MenuItemStatus.ACTIVE);
    }

    private static void setId(MenuItem item, UUID id) throws Exception {
        Field field = com.ikal.ops.common.domain.BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(item, id);
    }
}
