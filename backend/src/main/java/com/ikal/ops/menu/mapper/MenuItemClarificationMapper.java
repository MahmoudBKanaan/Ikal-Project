package com.ikal.ops.menu.mapper;

import com.ikal.ops.menu.domain.MenuItemClarification;
import com.ikal.ops.menu.dto.MenuItemClarificationResponse;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface MenuItemClarificationMapper {
    MenuItemClarificationResponse toResponse(MenuItemClarification clarification);

    List<MenuItemClarificationResponse> toResponses(List<MenuItemClarification> clarifications);
}
