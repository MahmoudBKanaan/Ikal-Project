package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ItemSpecificationImplementationTest {
    private static final Path MENU_ROOT = Path.of("src", "main", "java", "com", "ikal", "ops", "menu");
    private static final Path MIGRATION =
            Path.of("src", "main", "resources", "db", "migration", "V80__create_item_specifications.sql");

    @Test
    void implementationAndMigrationMatchSkbSectionNineteenEleven() throws Exception {
        assertThat(MENU_ROOT.resolve("domain/ItemSpecification.java")).exists();
        assertThat(MENU_ROOT.resolve("domain/SpecificationType.java")).exists();
        assertThat(MENU_ROOT.resolve("repository/ItemSpecificationRepository.java")).exists();
        assertThat(MENU_ROOT.resolve("dto/ItemSpecificationResponse.java")).exists();
        assertThat(MENU_ROOT.resolve("mapper/ItemSpecificationMapper.java")).exists();

        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);
        assertThat(sql)
                .contains("CREATE TABLE item_specifications")
                .contains("menu_item_id UUID NOT NULL REFERENCES menu_items(id)")
                .contains("name_en VARCHAR(255) NOT NULL")
                .contains("name_ar VARCHAR(255) NOT NULL")
                .contains("type VARCHAR(50) NOT NULL")
                .contains("required BOOLEAN NOT NULL")
                .contains("ck_item_specifications_type_valid");
    }
}
