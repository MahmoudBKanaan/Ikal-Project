package com.ikal.ops.menu.mapper;

import com.ikal.ops.menu.domain.Menu;
import com.ikal.ops.menu.dto.MenuResponse;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface MenuMapper {

    MenuResponse toResponse(Menu menu);

    List<MenuResponse> toResponses(List<Menu> menus);
}
