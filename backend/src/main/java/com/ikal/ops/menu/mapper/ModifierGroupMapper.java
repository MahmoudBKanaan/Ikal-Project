package com.ikal.ops.menu.mapper;

import com.ikal.ops.menu.domain.ModifierGroup;
import com.ikal.ops.menu.dto.ModifierGroupResponse;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ModifierGroupMapper {
    ModifierGroupResponse toResponse(ModifierGroup group);

    List<ModifierGroupResponse> toResponses(List<ModifierGroup> groups);
}
