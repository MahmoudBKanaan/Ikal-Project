package com.ikal.ops.outlet.mapper;

import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.dto.OutletResponse;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface OutletMapper {

    OutletResponse toResponse(Outlet outlet);

    List<OutletResponse> toResponses(List<Outlet> outlets);
}
