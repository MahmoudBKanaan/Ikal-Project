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
class ProductCategoryTest {

    @Test
    void createsActiveBilingualCompanyScopedCategory() {
        UUID companyId = UUID.randomUUID();

        ProductCategory category = new ProductCategory(companyId, "  Burgers  ", "  البرغر  ");

        assertThat(category.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(category.getNameEn()).isEqualTo("Burgers");
        assertThat(category.getNameAr()).isEqualTo("البرغر");
        assertThat(category.getStatus()).isEqualTo(ProductCategoryStatus.ACTIVE);
    }

    @Test
    void requiresCompanyAndBilingualNames() {
        UUID companyId = UUID.randomUUID();

        assertThatThrownBy(() -> new ProductCategory(null, "Burgers", "البرغر"))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("ikalCompanyId is required");
        assertThatThrownBy(() -> new ProductCategory(companyId, " ", "البرغر"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameEn is required");
        assertThatThrownBy(() -> new ProductCategory(companyId, "Burgers", " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameAr is required");
    }

    @Test
    void renamesAndControlsStatusLifecycle() {
        ProductCategory category =
                new ProductCategory(UUID.randomUUID(), "Burgers", "البرغر");

        category.rename("  Sandwiches  ", "  السندويشات  ");
        category.deactivate("menu restructuring");

        assertThat(category.getNameEn()).isEqualTo("Sandwiches");
        assertThat(category.getNameAr()).isEqualTo("السندويشات");
        assertThat(category.getStatus()).isEqualTo(ProductCategoryStatus.INACTIVE);

        category.activate();
        assertThat(category.getStatus()).isEqualTo(ProductCategoryStatus.ACTIVE);
        assertThatThrownBy(() -> category.deactivate(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("reason is required");
        assertThatThrownBy(() -> category.changeStatus(null, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("target status is required");
    }

    @Test
    void usesSkbJpaMapping() throws Exception {
        assertThat(ProductCategory.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(ProductCategory.class.getAnnotation(Table.class).name())
                .isEqualTo("product_categories");
        Constructor<ProductCategory> constructor = ProductCategory.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();
        assertField("nameEn", "name_en", false);
        assertField("nameAr", "name_ar", false);
        assertField("status", "status", false);
        assertThat(field("status").getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return ProductCategory.class.getDeclaredField(name);
    }

    private static void assertField(String fieldName, String columnName, boolean nullable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
