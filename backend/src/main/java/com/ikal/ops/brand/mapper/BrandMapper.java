package com.ikal.ops.brand.mapper;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.dto.BrandResponse;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface BrandMapper {

    BrandResponse toResponse(Brand brand);

    List<BrandResponse> toResponses(List<Brand> brands);
}
