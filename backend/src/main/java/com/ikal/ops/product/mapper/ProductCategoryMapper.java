package com.ikal.ops.product.mapper;

import com.ikal.ops.product.domain.ProductCategory;
import com.ikal.ops.product.dto.ProductCategoryResponse;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ProductCategoryMapper {

    ProductCategoryResponse toResponse(ProductCategory category);

    List<ProductCategoryResponse> toResponses(List<ProductCategory> categories);
}
