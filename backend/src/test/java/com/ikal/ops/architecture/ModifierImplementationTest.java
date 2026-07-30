package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ModifierImplementationTest {
    private static final Path MENU_ROOT = Path.of("src", "main", "java", "com", "ikal", "ops", "menu");
    private static final Path MIGRATION =
            Path.of("src", "main", "resources", "db", "migration", "V78__create_modifiers.sql");

    @Test
    void implementationAndMigrationMatchSkbSectionNineteenNine() throws Exception {
        assertThat(MENU_ROOT.resolve("domain/Modifier.java")).exists();
        assertThat(MENU_ROOT.resolve("domain/ModifierStatus.java")).exists();
        assertThat(MENU_ROOT.resolve("repository/ModifierRepository.java")).exists();
        assertThat(MENU_ROOT.resolve("dto/ModifierResponse.java")).exists();
        assertThat(MENU_ROOT.resolve("mapper/ModifierMapper.java")).exists();

        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);
        assertThat(sql)
                .contains("CREATE TABLE modifiers")
                .contains("modifier_group_id UUID NOT NULL REFERENCES modifier_groups(id)")
                .contains("name_en VARCHAR(255) NOT NULL")
                .contains("name_ar VARCHAR(255) NOT NULL")
                .contains("price_delta NUMERIC(19, 4) NOT NULL")
                .contains("ck_modifiers_status_valid");
    }
}
