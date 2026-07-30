package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class MenuCategoryImplementationTest {

    private static final Path MENU_ROOT =
            Path.of("src", "main", "java", "com", "ikal", "ops", "menu");
    private static final Path MIGRATION = Path.of(
            "src", "main", "resources", "db", "migration", "V74__create_menu_categories.sql");

    @Test
    void menuCategoryImplementationMatchesSkbModuleAndSchema() throws Exception {
        assertThat(MENU_ROOT.resolve("domain/MenuCategory.java")).exists();
        assertThat(MENU_ROOT.resolve("domain/MenuCategoryStatus.java")).exists();
        assertThat(MENU_ROOT.resolve("repository/MenuCategoryRepository.java")).exists();
        assertThat(MENU_ROOT.resolve("dto/MenuCategoryResponse.java")).exists();
        assertThat(MENU_ROOT.resolve("mapper/MenuCategoryMapper.java")).exists();

        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);
        assertThat(sql)
                .contains("CREATE TABLE menu_categories")
                .contains("menu_id UUID NOT NULL REFERENCES menus(id)")
                .contains("parent_category_id UUID REFERENCES menu_categories(id)")
                .contains("sort_order INTEGER NOT NULL DEFAULT 0")
                .contains("ck_menu_categories_not_self_parent")
                .contains("ck_menu_categories_sort_order_non_negative")
                .contains("status IN ('ACTIVE', 'INACTIVE')")
                .contains("ix_menu_categories_parent_category_id");
    }
}
