package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ItemSpecificationOptionImplementationTest {
    private static final Path MENU_ROOT = Path.of("src", "main", "java", "com", "ikal", "ops", "menu");
    private static final Path MIGRATION = Path.of(
            "src", "main", "resources", "db", "migration",
            "V81__create_item_specification_options.sql");

    @Test
    void implementationAndMigrationMatchSkbSectionNineteenTwelve() throws Exception {
        assertThat(MENU_ROOT.resolve("domain/ItemSpecificationOption.java")).exists();
        assertThat(MENU_ROOT.resolve("repository/ItemSpecificationOptionRepository.java")).exists();
        assertThat(MENU_ROOT.resolve("dto/ItemSpecificationOptionResponse.java")).exists();
        assertThat(MENU_ROOT.resolve("mapper/ItemSpecificationOptionMapper.java")).exists();

        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);
        assertThat(sql)
                .contains("CREATE TABLE item_specification_options")
                .contains("specification_id UUID NOT NULL REFERENCES item_specifications(id)")
                .contains("price_delta NUMERIC(19, 4) NOT NULL")
                .contains("sort_order INTEGER NOT NULL")
                .contains("default_option BOOLEAN NOT NULL")
                .contains("uq_item_specification_options_active_default");
    }
}
