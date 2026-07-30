package com.ikal.ops.menu.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.menu.domain.MenuItemClarification;
import com.ikal.ops.menu.domain.MenuItemClarificationType;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class MenuItemClarificationMapperTest {
    private final MenuItemClarificationMapper mapper =
            Mappers.getMapper(MenuItemClarificationMapper.class);

    @Test
    void mapsClarificationWithoutCollapsingItemIdentities() {
        UUID sourceItemId = UUID.randomUUID();
        UUID targetItemId = UUID.randomUUID();
        MenuItemClarification clarification = new MenuItemClarification(
                sourceItemId,
                targetItemId,
                null,
                null,
                MenuItemClarificationType.ALIAS,
                "Alternative customer-facing name");

        var response = mapper.toResponse(clarification);

        assertThat(response.sourceMenuItemId()).isEqualTo(sourceItemId);
        assertThat(response.targetMenuItemId()).isEqualTo(targetItemId);
        assertThat(response.clarificationType()).isEqualTo(MenuItemClarificationType.ALIAS);
        assertThat(response.reason()).isEqualTo("Alternative customer-facing name");
    }
}
