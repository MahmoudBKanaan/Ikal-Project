package com.ikal.ops.menu.mapper;

import com.ikal.ops.menu.domain.Modifier;
import com.ikal.ops.menu.dto.ModifierResponse;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ModifierMapper {
    ModifierResponse toResponse(Modifier modifier);

    List<ModifierResponse> toResponses(List<Modifier> modifiers);
}
