package com.ikal.ops.menu.mapper;

import com.ikal.ops.menu.domain.ItemSpecificationOption;
import com.ikal.ops.menu.dto.ItemSpecificationOptionResponse;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ItemSpecificationOptionMapper {
    ItemSpecificationOptionResponse toResponse(ItemSpecificationOption option);

    List<ItemSpecificationOptionResponse> toResponses(List<ItemSpecificationOption> options);
}
