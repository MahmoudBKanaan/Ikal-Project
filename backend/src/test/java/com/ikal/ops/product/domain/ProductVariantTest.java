package com.ikal.ops.product.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ProductVariantTest {

    @Test
    void createsActiveBilingualVariantWithNormalizedSku() {
        UUID productId = UUID.randomUUID();
        ProductVariant variant =
                new ProductVariant(productId, "  Large  ", "  كبير  ", " patty-lg ");

        assertThat(variant.getProductId()).isEqualTo(productId);
        assertThat(variant.getNameEn()).isEqualTo("Large");
        assertThat(variant.getNameAr()).isEqualTo("كبير");
        assertThat(variant.getSku()).isEqualTo("PATTY-LG");
        assertThat(variant.getStatus()).isEqualTo(ProductVariantStatus.ACTIVE);
    }

    @Test
    void validatesRequiredFieldsAndSkuFormat() {
        UUID productId = UUID.randomUUID();
        assertThatThrownBy(() -> new ProductVariant(null, "Large", "كبير", "PATTY-LG"))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("productId is required");
        assertThatThrownBy(() -> new ProductVariant(productId, " ", "كبير", "PATTY-LG"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameEn is required");
        assertThatThrownBy(() -> new ProductVariant(productId, "Large", " ", "PATTY-LG"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameAr is required");
        assertThatThrownBy(() -> new ProductVariant(productId, "Large", "كبير", "bad sku"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("sku format is invalid");
    }

    @Test
    void updatesMutableFieldsAndControlsLifecycle() {
        ProductVariant variant =
                new ProductVariant(UUID.randomUUID(), "Large", "كبير", "PATTY-LG");

        variant.rename("Extra Large", "كبير جداً");
        variant.changeSku("patty-xl");
        variant.deactivate("discontinued");

        assertThat(variant.getNameEn()).isEqualTo("Extra Large");
        assertThat(variant.getNameAr()).isEqualTo("كبير جداً");
        assertThat(variant.getSku()).isEqualTo("PATTY-XL");
        assertThat(variant.getStatus()).isEqualTo(ProductVariantStatus.INACTIVE);
        assertThatThrownBy(() -> variant.deactivate(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("reason is required");
    }

    @Test
    void usesSkbJpaMapping() throws Exception {
        assertThat(ProductVariant.class.getAnnotation(Entity.class)).isNotNull();
        Table table = ProductVariant.class.getAnnotation(Table.class);
        assertThat(table.name()).isEqualTo("product_variants");
        assertThat(table.uniqueConstraints())
                .extracting(constraint -> constraint.name())
                .containsExactly("uq_product_variants_sku");
        Constructor<ProductVariant> constructor = ProductVariant.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();
        assertField("productId", "product_id", false);
        assertField("nameEn", "name_en", false);
        assertField("nameAr", "name_ar", false);
        assertField("sku", "sku", false);
        assertField("status", "status", false);
        assertThat(field("status").getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return ProductVariant.class.getDeclaredField(name);
    }

    private static void assertField(String fieldName, String columnName, boolean nullable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
