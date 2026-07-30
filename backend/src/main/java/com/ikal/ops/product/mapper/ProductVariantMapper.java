package com.ikal.ops.product.mapper;

import com.ikal.ops.product.domain.ProductVariant;
import com.ikal.ops.product.dto.ProductVariantResponse;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ProductVariantMapper {

    ProductVariantResponse toResponse(ProductVariant variant);

    List<ProductVariantResponse> toResponses(List<ProductVariant> variants);
}
