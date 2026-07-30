package com.ikal.ops.menu.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.menu.domain.MenuItemModifierGroup;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class MenuItemModifierGroupMapperTest {
    private final MenuItemModifierGroupMapper mapper =
            Mappers.getMapper(MenuItemModifierGroupMapper.class);

    @Test
    void mapsAllSkbFields() {
        UUID menuItemId = UUID.randomUUID();
        UUID modifierGroupId = UUID.randomUUID();
        MenuItemModifierGroup link = new MenuItemModifierGroup(menuItemId, modifierGroupId, 4);

        var response = mapper.toResponse(link);

        assertThat(response.menuItemId()).isEqualTo(menuItemId);
        assertThat(response.modifierGroupId()).isEqualTo(modifierGroupId);
        assertThat(response.sortOrder()).isEqualTo(4);
    }
}
