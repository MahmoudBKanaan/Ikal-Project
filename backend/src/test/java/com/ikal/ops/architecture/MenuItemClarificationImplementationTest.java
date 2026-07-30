package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class MenuItemClarificationImplementationTest {
    private static final Path MIGRATION = Path.of(
            "src", "main", "resources", "db", "migration",
            "V85__create_menu_item_clarifications.sql");

    @Test
    void migrationSupportsSkbClarificationChoicesWithoutMergeBehavior() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("CREATE TABLE menu_item_clarifications")
                .contains("source_menu_item_id UUID NOT NULL REFERENCES menu_items(id)")
                .contains("target_menu_item_id UUID NOT NULL REFERENCES menu_items(id)")
                .contains("source_product_variant_id UUID REFERENCES product_variants(id)")
                .contains("target_product_variant_id UUID REFERENCES product_variants(id)")
                .contains("'DUPLICATE', 'ALIAS', 'SEPARATE_SKU'")
                .contains("ck_menu_item_clarifications_separate_sku")
                .doesNotContain("DELETE FROM menu_items")
                .doesNotContain("UPDATE menu_items");
    }
}
