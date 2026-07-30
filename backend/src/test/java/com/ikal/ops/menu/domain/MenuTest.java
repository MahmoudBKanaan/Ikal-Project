package com.ikal.ops.menu.domain;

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
class MenuTest {

    @Test
    void createsActiveBilingualBrandMenu() {
        UUID brandId = UUID.randomUUID();
        Menu menu = new Menu(brandId, "  Main Menu  ", "  القائمة الرئيسية  ");

        assertThat(menu.getBrandId()).isEqualTo(brandId);
        assertThat(menu.getNameEn()).isEqualTo("Main Menu");
        assertThat(menu.getNameAr()).isEqualTo("القائمة الرئيسية");
        assertThat(menu.getStatus()).isEqualTo(MenuStatus.ACTIVE);
    }

    @Test
    void requiresBrandAndBilingualNames() {
        UUID brandId = UUID.randomUUID();
        assertThatThrownBy(() -> new Menu(null, "Main", "الرئيسية"))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("brandId is required");
        assertThatThrownBy(() -> new Menu(brandId, " ", "الرئيسية"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameEn is required");
        assertThatThrownBy(() -> new Menu(brandId, "Main", " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameAr is required");
    }

    @Test
    void renamesAndControlsLifecycle() {
        Menu menu = new Menu(UUID.randomUUID(), "Main", "الرئيسية");

        menu.rename("Delivery Menu", "قائمة التوصيل");
        menu.deactivate("seasonal closure");

        assertThat(menu.getNameEn()).isEqualTo("Delivery Menu");
        assertThat(menu.getNameAr()).isEqualTo("قائمة التوصيل");
        assertThat(menu.getStatus()).isEqualTo(MenuStatus.INACTIVE);
        menu.activate();
        assertThat(menu.getStatus()).isEqualTo(MenuStatus.ACTIVE);
        assertThatThrownBy(() -> menu.deactivate(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("reason is required");
    }

    @Test
    void usesSkbJpaMapping() throws Exception {
        assertThat(Menu.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(Menu.class.getAnnotation(Table.class).name()).isEqualTo("menus");
        Constructor<Menu> constructor = Menu.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();
        assertField("brandId", "brand_id", false);
        assertField("nameEn", "name_en", false);
        assertField("nameAr", "name_ar", false);
        assertField("status", "status", false);
        assertThat(field("status").getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return Menu.class.getDeclaredField(name);
    }

    private static void assertField(String fieldName, String columnName, boolean nullable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
