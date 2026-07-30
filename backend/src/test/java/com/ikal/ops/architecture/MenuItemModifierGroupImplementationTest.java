package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class MenuItemModifierGroupImplementationTest {
    private static final Path MENU_ROOT = Path.of("src", "main", "java", "com", "ikal", "ops", "menu");
    private static final Path MIGRATION = Path.of(
            "src", "main", "resources", "db", "migration",
            "V79__create_menu_item_modifier_groups.sql");

    @Test
    void implementationAndMigrationMatchSkbSectionNineteenTen() throws Exception {
        assertThat(MENU_ROOT.resolve("domain/MenuItemModifierGroup.java")).exists();
        assertThat(MENU_ROOT.resolve("repository/MenuItemModifierGroupRepository.java")).exists();
        assertThat(MENU_ROOT.resolve("dto/MenuItemModifierGroupResponse.java")).exists();
        assertThat(MENU_ROOT.resolve("mapper/MenuItemModifierGroupMapper.java")).exists();

        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);
        assertThat(sql)
                .contains("CREATE TABLE menu_item_modifier_groups")
                .contains("menu_item_id UUID NOT NULL REFERENCES menu_items(id)")
                .contains("modifier_group_id UUID NOT NULL REFERENCES modifier_groups(id)")
                .contains("sort_order INTEGER NOT NULL")
                .contains("UNIQUE (menu_item_id, modifier_group_id)")
                .contains("ck_menu_item_modifier_groups_sort_order_non_negative");
    }
}
