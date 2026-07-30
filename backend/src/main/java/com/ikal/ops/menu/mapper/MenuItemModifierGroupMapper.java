package com.ikal.ops.menu.mapper;

import com.ikal.ops.menu.domain.MenuItemModifierGroup;
import com.ikal.ops.menu.dto.MenuItemModifierGroupResponse;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface MenuItemModifierGroupMapper {
    MenuItemModifierGroupResponse toResponse(MenuItemModifierGroup link);

    List<MenuItemModifierGroupResponse> toResponses(List<MenuItemModifierGroup> links);
}
