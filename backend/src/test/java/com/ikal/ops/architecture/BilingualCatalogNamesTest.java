package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.menu.domain.ItemSpecification;
import com.ikal.ops.menu.domain.Menu;
import com.ikal.ops.menu.domain.MenuCategory;
import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.domain.Modifier;
import com.ikal.ops.product.domain.Product;
import com.ikal.ops.product.domain.ProductCategory;
import com.ikal.ops.product.domain.ProductVariant;
import jakarta.persistence.Column;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BilingualCatalogNamesTest {
    private static final Path MIGRATIONS =
            Path.of("src", "main", "resources", "db", "migration");

    @Test
    void catalogEntitiesRequireEnglishAndArabicNames() throws Exception {
        assertBilingualName(ProductCategory.class, "nameEn", "name_en", "nameAr", "name_ar");
        assertBilingualName(MenuCategory.class, "nameEn", "name_en", "nameAr", "name_ar");
        assertBilingualName(Product.class, "nameEn", "name_en", "nameAr", "name_ar");
        assertBilingualName(ProductVariant.class, "nameEn", "name_en", "nameAr", "name_ar");
        assertBilingualName(Menu.class, "nameEn", "name_en", "nameAr", "name_ar");
        assertBilingualName(
                MenuItem.class,
                "displayNameEn",
                "display_name_en",
                "displayNameAr",
                "display_name_ar");
        assertBilingualName(Modifier.class, "nameEn", "name_en", "nameAr", "name_ar");
        assertBilingualName(ItemSpecification.class, "nameEn", "name_en", "nameAr", "name_ar");
    }

    @Test
    void migrationsRequireBothBilingualColumnsAndNonBlankConstraints() throws Exception {
        Map<String, String> tablesByMigration = Map.of(
                "V70__create_product_categories.sql", "product_categories",
                "V71__create_products.sql", "products",
                "V72__create_product_variants.sql", "product_variants",
                "V73__create_menus.sql", "menus",
                "V74__create_menu_categories.sql", "menu_categories",
                "V75__create_menu_items.sql", "menu_items",
                "V78__create_modifiers.sql", "modifiers",
                "V80__create_item_specifications.sql", "item_specifications");

        for (Map.Entry<String, String> entry : tablesByMigration.entrySet()) {
            String sql = Files.readString(
                    MIGRATIONS.resolve(entry.getKey()), StandardCharsets.UTF_8);
            String table = entry.getValue();
            String englishColumn = table.equals("menu_items") ? "display_name_en" : "name_en";
            String arabicColumn = table.equals("menu_items") ? "display_name_ar" : "name_ar";

            assertThat(sql)
                    .as("bilingual schema for %s", table)
                    .contains(englishColumn + " VARCHAR(255) NOT NULL")
                    .contains(arabicColumn + " VARCHAR(255) NOT NULL")
                    .contains("btrim(" + englishColumn + ") <> ''")
                    .contains("btrim(" + arabicColumn + ") <> ''");
        }
    }

    @Test
    void ArabicNamesRoundTripThroughDomainModels() {
        String arabicName = "\u0645\u0646\u062a\u062c \u0627\u062e\u062a\u0628\u0627\u0631\u064a";
        ProductCategory category = new ProductCategory(
                java.util.UUID.randomUUID(), "Test category", arabicName);
        Menu menu = new Menu(java.util.UUID.randomUUID(), "Test menu", arabicName);

        assertThat(category.getNameAr()).isEqualTo(arabicName);
        assertThat(menu.getNameAr()).isEqualTo(arabicName);
    }

    private static void assertBilingualName(
            Class<?> entity,
            String englishField,
            String englishColumn,
            String arabicField,
            String arabicColumn) throws Exception {
        assertRequiredColumn(entity.getDeclaredField(englishField), englishColumn);
        assertRequiredColumn(entity.getDeclaredField(arabicField), arabicColumn);
    }

    private static void assertRequiredColumn(Field field, String expectedName) {
        Column column = field.getAnnotation(Column.class);
        assertThat(column).as("@Column on %s", field).isNotNull();
        assertThat(column.name()).isEqualTo(expectedName);
        assertThat(column.nullable()).isFalse();
    }
}
