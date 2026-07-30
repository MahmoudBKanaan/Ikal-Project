package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class MenuImplementationTest {

    private static final Path MENU_ROOT =
            Path.of("src", "main", "java", "com", "ikal", "ops", "menu");
    private static final Path MIGRATION =
            Path.of("src", "main", "resources", "db", "migration", "V73__create_menus.sql");

    @Test
    void menuImplementationMatchesSkbModuleAndSchema() throws Exception {
        assertThat(MENU_ROOT.resolve("domain/Menu.java")).exists();
        assertThat(MENU_ROOT.resolve("domain/MenuStatus.java")).exists();
        assertThat(MENU_ROOT.resolve("repository/MenuRepository.java")).exists();
        assertThat(MENU_ROOT.resolve("dto/MenuResponse.java")).exists();
        assertThat(MENU_ROOT.resolve("mapper/MenuMapper.java")).exists();

        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);
        assertThat(sql)
                .contains("CREATE TABLE menus")
                .contains("brand_id UUID NOT NULL REFERENCES brands(id)")
                .contains("name_en VARCHAR(255) NOT NULL")
                .contains("name_ar VARCHAR(255) NOT NULL")
                .contains("status IN ('ACTIVE', 'INACTIVE')")
                .contains("ix_menus_brand_id")
                .contains("ix_menus_deleted_at");
    }
}
