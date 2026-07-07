package com.ikal.ops.organization.mapper;

import com.ikal.ops.organization.domain.Brand;
import com.ikal.ops.organization.dto.BrandResponse;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface BrandMapper {

    BrandResponse toResponse(Brand brand);

    List<BrandResponse> toResponses(List<Brand> brands);
}
