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
class ProductTest {

    @Test
    void storesBilingualDescriptionsAsAnOptionalPair() {
        Product product = new Product(
                UUID.randomUUID(), null, "Patty", "Patty Arabic", ProductType.SEMI_FINISHED, "KG");

        product.updateDescription(
                "  Reusable beef patty  ",
                "  \u0642\u0631\u0635 \u0644\u062d\u0645 \u0642\u0627\u0628\u0644 \u0644\u0625\u0639\u0627\u062f\u0629 \u0627\u0644\u0627\u0633\u062a\u062e\u062f\u0627\u0645  ");

        assertThat(product.getDescriptionEn()).isEqualTo("Reusable beef patty");
        assertThat(product.getDescriptionAr())
                .isEqualTo("\u0642\u0631\u0635 \u0644\u062d\u0645 \u0642\u0627\u0628\u0644 \u0644\u0625\u0639\u0627\u062f\u0629 \u0627\u0644\u0627\u0633\u062a\u062e\u062f\u0627\u0645");

        product.updateDescription(null, " ");
        assertThat(product.getDescriptionEn()).isNull();
        assertThat(product.getDescriptionAr()).isNull();
    }

    @Test
    void rejectsSingleLanguageProductDescription() {
        Product product = new Product(
                UUID.randomUUID(), null, "Patty", "Patty Arabic", ProductType.SEMI_FINISHED, "KG");

        assertThatThrownBy(() -> product.updateDescription("English only", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("descriptionEn and descriptionAr must be provided together");
        assertThatThrownBy(() -> product.updateDescription(null, "Arabic only"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("descriptionEn and descriptionAr must be provided together");
    }

    @Test
    void createsActiveBilingualProductWithOptionalCategory() {
        UUID companyId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        Product product = new Product(
                companyId, categoryId, "  Beef Patty  ", "  قرص لحم  ",
                ProductType.SEMI_FINISHED, " kg ");

        assertThat(product.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(product.getProductCategoryId()).isEqualTo(categoryId);
        assertThat(product.getNameEn()).isEqualTo("Beef Patty");
        assertThat(product.getNameAr()).isEqualTo("قرص لحم");
        assertThat(product.getProductType()).isEqualTo(ProductType.SEMI_FINISHED);
        assertThat(product.getBaseUnit()).isEqualTo("KG");
        assertThat(product.getStatus()).isEqualTo(ProductStatus.ACTIVE);
    }

    @Test
    void allowsProductWithoutCategoryAndSupportsCategoryChanges() {
        Product product = new Product(
                UUID.randomUUID(), null, "Salt", "ملح", ProductType.RAW_MATERIAL, "g");
        UUID categoryId = UUID.randomUUID();

        assertThat(product.getProductCategoryId()).isNull();
        product.assignCategory(categoryId);
        assertThat(product.getProductCategoryId()).isEqualTo(categoryId);
        product.clearCategory();
        assertThat(product.getProductCategoryId()).isNull();
    }

    @Test
    void validatesRequiredIdentityAndLifecycleFields() {
        UUID companyId = UUID.randomUUID();
        assertThatThrownBy(() -> new Product(
                        null, null, "Salt", "ملح", ProductType.RAW_MATERIAL, "G"))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("ikalCompanyId is required");
        assertThatThrownBy(() -> new Product(
                        companyId, null, " ", "ملح", ProductType.RAW_MATERIAL, "G"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameEn is required");
        assertThatThrownBy(() -> new Product(
                        companyId, null, "Salt", " ", ProductType.RAW_MATERIAL, "G"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameAr is required");
        assertThatThrownBy(() -> new Product(companyId, null, "Salt", "ملح", null, "G"))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("productType is required");
        assertThatThrownBy(() -> new Product(
                        companyId, null, "Salt", "ملح", ProductType.RAW_MATERIAL, " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("baseUnit is required");
    }

    @Test
    void updatesMutableFieldsAndControlsStatusLifecycle() {
        Product product = new Product(
                UUID.randomUUID(), null, "Patty", "قرص", ProductType.SEMI_FINISHED, "KG");

        product.rename("Burger Patty", "قرص برغر");
        product.changeProductType(ProductType.FINISHED_GOOD);
        product.changeBaseUnit("piece");
        product.deactivate("discontinued");

        assertThat(product.getNameEn()).isEqualTo("Burger Patty");
        assertThat(product.getNameAr()).isEqualTo("قرص برغر");
        assertThat(product.getProductType()).isEqualTo(ProductType.FINISHED_GOOD);
        assertThat(product.getBaseUnit()).isEqualTo("PIECE");
        assertThat(product.getStatus()).isEqualTo(ProductStatus.INACTIVE);
        assertThatThrownBy(() -> product.deactivate(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("reason is required");
    }

    @Test
    void usesSkbJpaMapping() throws Exception {
        assertThat(Product.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(Product.class.getAnnotation(Table.class).name()).isEqualTo("products");
        Constructor<Product> constructor = Product.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();
        assertField("productCategoryId", "product_category_id", true);
        assertField("nameEn", "name_en", false);
        assertField("nameAr", "name_ar", false);
        assertField("descriptionEn", "description_en", true);
        assertField("descriptionAr", "description_ar", true);
        assertField("productType", "product_type", false);
        assertField("baseUnit", "base_unit", false);
        assertField("status", "status", false);
        assertThat(field("productType").getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
        assertThat(field("status").getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return Product.class.getDeclaredField(name);
    }

    private static void assertField(String fieldName, String columnName, boolean nullable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
