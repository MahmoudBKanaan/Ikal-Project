package com.ikal.ops.product.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.product.domain.ProductCategory;
import com.ikal.ops.product.domain.ProductCategoryStatus;
import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class ProductCategoryMapperTest {

    private final ProductCategoryMapper mapper = Mappers.getMapper(ProductCategoryMapper.class);

    @Test
    void mapsCategoryAndCategoryLists() throws Exception {
        UUID categoryId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        ProductCategory category = new ProductCategory(companyId, "Burgers", "البرغر");
        setId(category, categoryId);

        var response = mapper.toResponse(category);

        assertThat(response.id()).isEqualTo(categoryId);
        assertThat(response.ikalCompanyId()).isEqualTo(companyId);
        assertThat(response.nameEn()).isEqualTo("Burgers");
        assertThat(response.nameAr()).isEqualTo("البرغر");
        assertThat(response.status()).isEqualTo(ProductCategoryStatus.ACTIVE);
        assertThat(mapper.toResponses(List.of(category))).containsExactly(response);
    }

    private static void setId(ProductCategory category, UUID id) throws Exception {
        Field field = com.ikal.ops.common.domain.BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(category, id);
    }
}
