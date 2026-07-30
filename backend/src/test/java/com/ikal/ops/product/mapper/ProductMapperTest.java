package com.ikal.ops.product.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.product.domain.Product;
import com.ikal.ops.product.domain.ProductStatus;
import com.ikal.ops.product.domain.ProductType;
import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class ProductMapperTest {

    private final ProductMapper mapper = Mappers.getMapper(ProductMapper.class);

    @Test
    void mapsProductAndProductLists() throws Exception {
        UUID id = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        Product product = new Product(
                companyId, categoryId, "Beef Patty", "قرص لحم", ProductType.SEMI_FINISHED, "KG");
        product.updateDescription(
                "Reusable beef patty",
                "\u0642\u0631\u0635 \u0644\u062d\u0645 \u0642\u0627\u0628\u0644 \u0644\u0644\u0627\u0633\u062a\u062e\u062f\u0627\u0645");
        setId(product, id);

        var response = mapper.toResponse(product);

        assertThat(response.id()).isEqualTo(id);
        assertThat(response.ikalCompanyId()).isEqualTo(companyId);
        assertThat(response.productCategoryId()).isEqualTo(categoryId);
        assertThat(response.nameAr()).isEqualTo("قرص لحم");
        assertThat(response.descriptionEn()).isEqualTo("Reusable beef patty");
        assertThat(response.descriptionAr())
                .isEqualTo("\u0642\u0631\u0635 \u0644\u062d\u0645 \u0642\u0627\u0628\u0644 \u0644\u0644\u0627\u0633\u062a\u062e\u062f\u0627\u0645");
        assertThat(response.productType()).isEqualTo(ProductType.SEMI_FINISHED);
        assertThat(response.baseUnit()).isEqualTo("KG");
        assertThat(response.status()).isEqualTo(ProductStatus.ACTIVE);
        assertThat(mapper.toResponses(List.of(product))).containsExactly(response);
    }

    private static void setId(Product product, UUID id) throws Exception {
        Field field = com.ikal.ops.common.domain.BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(product, id);
    }
}
