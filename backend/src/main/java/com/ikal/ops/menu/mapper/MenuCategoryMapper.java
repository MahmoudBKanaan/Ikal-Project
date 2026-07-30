package com.ikal.ops.menu.mapper;

import com.ikal.ops.menu.domain.MenuCategory;
import com.ikal.ops.menu.dto.MenuCategoryResponse;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface MenuCategoryMapper {

    MenuCategoryResponse toResponse(MenuCategory category);

    List<MenuCategoryResponse> toResponses(List<MenuCategory> categories);
}
