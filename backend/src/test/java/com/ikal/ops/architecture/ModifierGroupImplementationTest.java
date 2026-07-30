package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ModifierGroupImplementationTest {
    private static final Path MENU_ROOT = Path.of("src", "main", "java", "com", "ikal", "ops", "menu");
    private static final Path MIGRATION =
            Path.of("src", "main", "resources", "db", "migration", "V77__create_modifier_groups.sql");

    @Test
    void implementationAndMigrationMatchSkbSectionNineteenEight() throws Exception {
        assertThat(MENU_ROOT.resolve("domain/ModifierGroup.java")).exists();
        assertThat(MENU_ROOT.resolve("domain/ModifierGroupStatus.java")).exists();
        assertThat(MENU_ROOT.resolve("repository/ModifierGroupRepository.java")).exists();
        assertThat(MENU_ROOT.resolve("dto/ModifierGroupResponse.java")).exists();
        assertThat(MENU_ROOT.resolve("mapper/ModifierGroupMapper.java")).exists();

        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);
        assertThat(sql)
                .contains("CREATE TABLE modifier_groups")
                .contains("brand_id UUID NOT NULL REFERENCES brands(id)")
                .contains("required BOOLEAN NOT NULL")
                .contains("min_selections INTEGER NOT NULL")
                .contains("max_selections INTEGER NOT NULL")
                .contains("ck_modifier_groups_required_minimum");
    }
}
