package com.ikal.ops.menu.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.lang.reflect.Field;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class MenuItemTest {

    @Test
    void createsActiveBrandSpecificItemWithOptionalProductAndStation() {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID menuId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        MenuItem item = new MenuItem(
                companyId, brandId, menuId, categoryId, null,
                "  Classic Burger  ", "  برغر كلاسيك  ",
                "  Beef burger  ", "  برغر لحم  ", null, 12, KitchenStationType.GRILL);

        assertThat(item.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(item.getBrandId()).isEqualTo(brandId);
        assertThat(item.getMenuId()).isEqualTo(menuId);
        assertThat(item.getMenuCategoryId()).isEqualTo(categoryId);
        assertThat(item.getProductId()).isNull();
        assertThat(item.getDisplayNameAr()).isEqualTo("برغر كلاسيك");
        assertThat(item.getDescriptionAr()).isEqualTo("برغر لحم");
        assertThat(item.getEstimatedPrepMinutes()).isEqualTo(12);
        assertThat(item.getPreparationStation()).isEqualTo(KitchenStationType.GRILL);
        assertThat(item.getStatus()).isEqualTo(MenuItemStatus.ACTIVE);
    }

    @Test
    void supportsProductCategoryDisplayAndPreparationUpdates() {
        MenuItem item = item();
        UUID productId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();

        item.assignProduct(productId);
        item.moveToCategory(categoryId);
        item.updateDisplay("Spicy Burger", "برغر حار", "Spicy beef", "لحم حار", "menu/spicy.webp");
        item.updatePreparation(8, KitchenStationType.FRYER);
        item.updateNutrition(615);
        item.deactivate("temporarily unavailable");

        assertThat(item.getProductId()).isEqualTo(productId);
        assertThat(item.getMenuCategoryId()).isEqualTo(categoryId);
        assertThat(item.getImageFileId()).isEqualTo("menu/spicy.webp");
        assertThat(item.getEstimatedPrepMinutes()).isEqualTo(8);
        assertThat(item.getPreparationStation()).isEqualTo(KitchenStationType.FRYER);
        assertThat(item.getCaloriesKcal()).isEqualTo(615);
        assertThat(item.getStatus()).isEqualTo(MenuItemStatus.INACTIVE);
        item.clearProduct();
        assertThat(item.getProductId()).isNull();
    }

    @Test
    void validatesRequiredOwnershipContentAndPreparationTime() {
        UUID id = UUID.randomUUID();
        assertThatThrownBy(() -> new MenuItem(
                        null, id, id, id, null, "Item", "عنصر", "Description", "وصف", null, 1, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("ikalCompanyId is required");
        assertThatThrownBy(() -> new MenuItem(
                        id, null, id, id, null, "Item", "عنصر", "Description", "وصف", null, 1, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("brandId is required");
        assertThatThrownBy(() -> new MenuItem(
                        id, id, id, id, null, "Item", " ", "Description", "وصف", null, 1, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("displayNameAr is required");
        assertThatThrownBy(() -> new MenuItem(
                        id, id, id, id, null, "Item", "عنصر", "Description", "وصف", null, -1, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("estimatedPrepMinutes must be non-negative");
        assertThatThrownBy(() -> item().updateNutrition(-1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("caloriesKcal must be zero or greater");
    }

    @Test
    void usesSkbJpaMapping() throws Exception {
        assertThat(MenuItem.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(MenuItem.class.getAnnotation(Table.class).name()).isEqualTo("menu_items");
        assertField("brandId", "brand_id", false);
        assertField("menuId", "menu_id", false);
        assertField("menuCategoryId", "menu_category_id", false);
        assertField("productId", "product_id", true);
        assertField("displayNameEn", "display_name_en", false);
        assertField("displayNameAr", "display_name_ar", false);
        assertField("descriptionEn", "description_en", false);
        assertField("descriptionAr", "description_ar", false);
        assertField("normalizedSearchText", "normalized_search_text", false);
        assertField("imageFileId", "image_file_id", true);
        assertField("estimatedPrepMinutes", "estimated_prep_minutes", false);
        assertField("preparationStation", "preparation_station", true);
        assertField("status", "status", false);
        assertThat(field("preparationStation").getAnnotation(Enumerated.class).value())
                .isEqualTo(EnumType.STRING);
    }

    private static MenuItem item() {
        return new MenuItem(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), null,
                "Burger", "برغر", "Beef burger", "برغر لحم", null, 10, null);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return MenuItem.class.getDeclaredField(name);
    }

    private static void assertField(String fieldName, String columnName, boolean nullable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
