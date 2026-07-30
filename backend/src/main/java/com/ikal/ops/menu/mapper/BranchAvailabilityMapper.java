package com.ikal.ops.menu.mapper;

import com.ikal.ops.menu.domain.BranchAvailability;
import com.ikal.ops.menu.dto.BranchAvailabilityResponse;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface BranchAvailabilityMapper {
    BranchAvailabilityResponse toResponse(BranchAvailability availability);

    List<BranchAvailabilityResponse> toResponses(List<BranchAvailability> availabilities);
}
