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
class MenuCategoryTest {

    @Test
    void createsActiveRootAndChildCategoriesWithOrdering() {
        UUID menuId = UUID.randomUUID();
        UUID parentId = UUID.randomUUID();
        MenuCategory root = new MenuCategory(menuId, null, "Mains", "الأطباق الرئيسية", 0);
        MenuCategory child = new MenuCategory(menuId, parentId, "Burgers", "البرغر", 1);

        assertThat(root.getParentCategoryId()).isNull();
        assertThat(child.getMenuId()).isEqualTo(menuId);
        assertThat(child.getParentCategoryId()).isEqualTo(parentId);
        assertThat(child.getNameAr()).isEqualTo("البرغر");
        assertThat(child.getSortOrder()).isEqualTo(1);
        assertThat(child.getStatus()).isEqualTo(MenuCategoryStatus.ACTIVE);
    }

    @Test
    void validatesRequiredFieldsAndNonnegativeSortOrder() {
        UUID menuId = UUID.randomUUID();
        assertThatThrownBy(() -> new MenuCategory(null, null, "Mains", "الرئيسية", 0))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("menuId is required");
        assertThatThrownBy(() -> new MenuCategory(menuId, null, " ", "الرئيسية", 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameEn is required");
        assertThatThrownBy(() -> new MenuCategory(menuId, null, "Mains", " ", 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameAr is required");
        assertThatThrownBy(() -> new MenuCategory(menuId, null, "Mains", "الرئيسية", -1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("sortOrder must be non-negative");
    }

    @Test
    void updatesHierarchyOrderNamesAndLifecycle() throws Exception {
        UUID categoryId = UUID.randomUUID();
        UUID parentId = UUID.randomUUID();
        MenuCategory category =
                new MenuCategory(UUID.randomUUID(), null, "Mains", "الرئيسية", 0);
        setId(category, categoryId);

        category.moveUnder(parentId);
        category.changeSortOrder(4);
        category.rename("Hot Mains", "الأطباق الساخنة");
        category.deactivate("hidden from menu");

        assertThat(category.getParentCategoryId()).isEqualTo(parentId);
        assertThat(category.getSortOrder()).isEqualTo(4);
        assertThat(category.getNameAr()).isEqualTo("الأطباق الساخنة");
        assertThat(category.getStatus()).isEqualTo(MenuCategoryStatus.INACTIVE);
        assertThatThrownBy(() -> category.moveUnder(categoryId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("category cannot be its own parent");
    }

    @Test
    void usesSkbJpaMapping() throws Exception {
        assertThat(MenuCategory.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(MenuCategory.class.getAnnotation(Table.class).name()).isEqualTo("menu_categories");
        assertField("menuId", "menu_id", false);
        assertField("parentCategoryId", "parent_category_id", true);
        assertField("nameEn", "name_en", false);
        assertField("nameAr", "name_ar", false);
        assertField("sortOrder", "sort_order", false);
        assertField("status", "status", false);
        assertThat(field("status").getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return MenuCategory.class.getDeclaredField(name);
    }

    private static void setId(MenuCategory category, UUID id) throws Exception {
        Field field = com.ikal.ops.common.domain.BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(category, id);
    }

    private static void assertField(String fieldName, String columnName, boolean nullable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
