package com.ikal.ops.menu.mapper;

import com.ikal.ops.menu.domain.ItemSpecification;
import com.ikal.ops.menu.dto.ItemSpecificationResponse;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ItemSpecificationMapper {
    ItemSpecificationResponse toResponse(ItemSpecification specification);

    List<ItemSpecificationResponse> toResponses(List<ItemSpecification> specifications);
}
