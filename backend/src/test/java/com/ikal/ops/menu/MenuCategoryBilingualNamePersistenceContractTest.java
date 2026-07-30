package com.ikal.ops.menu;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.menu.domain.MenuCategory;
import com.ikal.ops.menu.dto.MenuCategoryResponse;
import com.ikal.ops.menu.dto.PublicMenuCategoryResponse;
import jakarta.persistence.Column;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class MenuCategoryBilingualNamePersistenceContractTest {

    @Test
    void menuCategoryMapsEnglishAndArabicNamesToExplicitRequiredColumns() throws Exception {
        assertColumn("nameEn", "name_en");
        assertColumn("nameAr", "name_ar");
    }

    @Test
    void menuCategorySchemaCreatesAndConstrainsBothNameColumns() throws Exception {
        String migration = Files.readString(Path.of("src", "main", "resources", "db",
                "migration", "V74__create_menu_categories.sql"));

        assertThat(migration).contains("CREATE TABLE menu_categories",
                "name_en VARCHAR(255) NOT NULL", "name_ar VARCHAR(255) NOT NULL",
                "ck_menu_categories_name_en_not_blank", "CHECK (btrim(name_en) <> '')",
                "ck_menu_categories_name_ar_not_blank", "CHECK (btrim(name_ar) <> '')");
    }

    @Test
    void constructorAndRenameRequireBothLanguages() {
        MenuCategory category = new MenuCategory(
                UUID.randomUUID(), null, "Coffee", "القهوة", 0);

        assertThat(category.getNameEn()).isEqualTo("Coffee");
        assertThat(category.getNameAr()).isEqualTo("القهوة");
        category.rename("Cold coffee", "القهوة الباردة");
        assertThat(category.getNameEn()).isEqualTo("Cold coffee");
        assertThat(category.getNameAr()).isEqualTo("القهوة الباردة");

        assertThatThrownBy(() -> new MenuCategory(
                UUID.randomUUID(), null, "Coffee", " ", 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameAr is required");
        assertThatThrownBy(() -> category.rename(" ", "القهوة"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameEn is required");
    }

    @Test
    void managementAndPublicContractsExposeBothNames() {
        assertThat(componentNames(MenuCategoryResponse.class)).contains("nameEn", "nameAr");
        assertThat(componentNames(PublicMenuCategoryResponse.class)).contains("nameEn", "nameAr");
    }

    @Test
    void repositoryAndMapperPreserveBothLanguageValues() throws Exception {
        String repository = source("menu/repository/MenuCategoryRepository.java");
        String mapper = source("menu/mapper/MenuCategoryMapper.java");

        assertThat(repository).contains("category.nameEn", "category.nameAr");
        assertThat(mapper).contains("MenuCategoryResponse", "MenuCategory category");
    }

    private static void assertColumn(String fieldName, String columnName) throws Exception {
        Field field = MenuCategory.class.getDeclaredField(fieldName);
        Column column = field.getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isFalse();
        assertThat(column.length()).isEqualTo(255);
    }

    private static String[] componentNames(Class<?> type) {
        return Arrays.stream(type.getRecordComponents())
                .map(component -> component.getName()).toArray(String[]::new);
    }

    private static String source(String relativePath) throws Exception {
        return Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops")
                .resolve(relativePath));
    }
}
