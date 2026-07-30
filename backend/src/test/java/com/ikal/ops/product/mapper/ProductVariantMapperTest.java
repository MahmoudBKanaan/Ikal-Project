package com.ikal.ops.product.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.product.domain.ProductVariant;
import com.ikal.ops.product.domain.ProductVariantStatus;
import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class ProductVariantMapperTest {

    private final ProductVariantMapper mapper = Mappers.getMapper(ProductVariantMapper.class);

    @Test
    void mapsVariantAndVariantLists() throws Exception {
        UUID id = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        ProductVariant variant = new ProductVariant(productId, "Large", "كبير", "PATTY-LG");
        setId(variant, id);

        var response = mapper.toResponse(variant);

        assertThat(response.id()).isEqualTo(id);
        assertThat(response.productId()).isEqualTo(productId);
        assertThat(response.nameAr()).isEqualTo("كبير");
        assertThat(response.sku()).isEqualTo("PATTY-LG");
        assertThat(response.status()).isEqualTo(ProductVariantStatus.ACTIVE);
        assertThat(mapper.toResponses(List.of(variant))).containsExactly(response);
    }

    private static void setId(ProductVariant variant, UUID id) throws Exception {
        Field field = com.ikal.ops.common.domain.BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(variant, id);
    }
}
