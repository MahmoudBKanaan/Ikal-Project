package com.ikal.ops.menu.mapper;

import com.ikal.ops.menu.domain.MenuItemPrice;
import com.ikal.ops.menu.dto.MenuItemPriceResponse;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface MenuItemPriceMapper {
    @org.mapstruct.Mapping(target = "price", expression = "java(price.getPrice().toPlainString())")
    MenuItemPriceResponse toResponse(MenuItemPrice price);

    List<MenuItemPriceResponse> toResponses(List<MenuItemPrice> prices);
}
