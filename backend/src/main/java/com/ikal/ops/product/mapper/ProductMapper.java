package com.ikal.ops.product.mapper;

import com.ikal.ops.product.domain.Product;
import com.ikal.ops.product.dto.ProductResponse;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface ProductMapper {

    ProductResponse toResponse(Product product);

    List<ProductResponse> toResponses(List<Product> products);
}
