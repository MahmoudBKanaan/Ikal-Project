package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class MenuItemImplementationTest {
    private static final Path MENU_ROOT = Path.of("src", "main", "java", "com", "ikal", "ops", "menu");
    private static final Path MIGRATION =
            Path.of("src", "main", "resources", "db", "migration", "V75__create_menu_items.sql");

    @Test
    void menuItemImplementationMatchesSkbModuleAndSchema() throws Exception {
        assertThat(MENU_ROOT.resolve("domain/MenuItem.java")).exists();
        assertThat(MENU_ROOT.resolve("domain/MenuItemStatus.java")).exists();
        assertThat(MENU_ROOT.resolve("domain/KitchenStationType.java")).exists();
        assertThat(MENU_ROOT.resolve("repository/MenuItemRepository.java")).exists();
        assertThat(MENU_ROOT.resolve("dto/MenuItemResponse.java")).exists();
        assertThat(MENU_ROOT.resolve("mapper/MenuItemMapper.java")).exists();
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);
        assertThat(sql)
                .contains("CREATE TABLE menu_items")
                .contains("ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id)")
                .contains("brand_id UUID NOT NULL REFERENCES brands(id)")
                .contains("menu_id UUID NOT NULL REFERENCES menus(id)")
                .contains("menu_category_id UUID NOT NULL REFERENCES menu_categories(id)")
                .contains("product_id UUID REFERENCES products(id)")
                .contains("estimated_prep_minutes INTEGER NOT NULL")
                .contains("ix_menu_items_company_brand_menu");
    }
}
