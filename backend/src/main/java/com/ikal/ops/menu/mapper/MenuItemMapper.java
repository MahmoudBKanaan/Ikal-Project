package com.ikal.ops.menu.mapper;

import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.dto.MenuItemResponse;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface MenuItemMapper {
    MenuItemResponse toResponse(MenuItem item);

    List<MenuItemResponse> toResponses(List<MenuItem> items);
}
