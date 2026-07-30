package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.dto.MenuItemResponse;
import com.ikal.ops.product.domain.Product;
import com.ikal.ops.product.dto.ProductResponse;
import com.ikal.ops.security.domain.Permission;
import com.ikal.ops.security.dto.PermissionResponse;
import jakarta.persistence.Column;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BilingualDescriptionsTest {
    private static final Path MIGRATIONS =
            Path.of("src", "main", "resources", "db", "migration");

    @Test
    void implementedSkbEntitiesExposeEnglishAndArabicDescriptions() throws Exception {
        assertColumn(MenuItem.class, "descriptionEn", "description_en", false);
        assertColumn(MenuItem.class, "descriptionAr", "description_ar", false);
        assertColumn(Permission.class, "descriptionEn", "description_en", true);
        assertColumn(Permission.class, "descriptionAr", "description_ar", true);
        assertColumn(Product.class, "descriptionEn", "description_en", true);
        assertColumn(Product.class, "descriptionAr", "description_ar", true);
    }

    @Test
    void managementResponsesExposeBothDescriptionLanguages() {
        assertThat(recordComponents(MenuItemResponse.class))
                .contains("descriptionEn", "descriptionAr");
        assertThat(recordComponents(PermissionResponse.class))
                .contains("descriptionEn", "descriptionAr");
        assertThat(recordComponents(ProductResponse.class))
                .contains("descriptionEn", "descriptionAr");
    }

    @Test
    void menuItemMigrationRequiresBothNonBlankDescriptions() throws Exception {
        String sql = Files.readString(
                MIGRATIONS.resolve("V75__create_menu_items.sql"), StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("description_en TEXT NOT NULL")
                .contains("description_ar TEXT NOT NULL")
                .contains("ck_menu_items_description_en_not_blank")
                .contains("ck_menu_items_description_ar_not_blank");
    }

    @Test
    void permissionSchemaAndActiveMvpSeedCarryBothDescriptionLanguages() throws Exception {
        String schema = Files.readString(
                MIGRATIONS.resolve("V2__create_security_and_audit_tables.sql"),
                StandardCharsets.UTF_8);
        String seed = Files.readString(
                MIGRATIONS.resolve("V42__seed_security_active_mvp_permissions.sql"),
                StandardCharsets.UTF_8);

        assertThat(schema)
                .contains("description_en TEXT")
                .contains("description_ar TEXT");
        assertThat(seed)
                .contains("description_en, description_ar")
                .contains("description_en = EXCLUDED.description_en")
                .contains("description_ar = EXCLUDED.description_ar");
    }

    @Test
    void ArabicDescriptionsRoundTripWithoutSharingTheEnglishField() {
        String english = "Fresh grilled chicken";
        String arabic = "\u062f\u062c\u0627\u062c \u0645\u0634\u0648\u064a \u0637\u0627\u0632\u062c";
        MenuItem item = new MenuItem(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                null,
                "Grilled chicken",
                "\u062f\u062c\u0627\u062c \u0645\u0634\u0648\u064a",
                english,
                arabic,
                null,
                15,
                null);
        Permission permission = new Permission(
                "menu.item.read", "menu", "item", "read");
        permission.renameDescription("Read menu items", "\u0639\u0631\u0636 \u0639\u0646\u0627\u0635\u0631 \u0627\u0644\u0642\u0627\u0626\u0645\u0629");

        assertThat(item.getDescriptionEn()).isEqualTo(english);
        assertThat(item.getDescriptionAr()).isEqualTo(arabic);
        assertThat(item.getDescriptionAr()).isNotEqualTo(item.getDescriptionEn());
        assertThat(permission.getDescriptionAr())
                .isEqualTo("\u0639\u0631\u0636 \u0639\u0646\u0627\u0635\u0631 \u0627\u0644\u0642\u0627\u0626\u0645\u0629");
    }

    @Test
    void productDescriptionMigrationRequiresACompleteLanguagePair() throws Exception {
        String sql = Files.readString(
                MIGRATIONS.resolve("V83__add_bilingual_product_descriptions.sql"),
                StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("ADD COLUMN description_en TEXT")
                .contains("ADD COLUMN description_ar TEXT")
                .contains("ck_products_description_language_pair")
                .contains("description_en IS NULL AND description_ar IS NULL")
                .contains("btrim(description_en) <> ''")
                .contains("btrim(description_ar) <> ''");
    }

    private static void assertColumn(
            Class<?> entity, String fieldName, String columnName, boolean nullable)
            throws Exception {
        Field field = entity.getDeclaredField(fieldName);
        Column column = field.getAnnotation(Column.class);

        assertThat(column).as("@Column on %s.%s", entity.getSimpleName(), fieldName).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }

    private static String[] recordComponents(Class<?> recordType) {
        return Arrays.stream(recordType.getRecordComponents())
                .map(component -> component.getName())
                .toArray(String[]::new);
    }
}
