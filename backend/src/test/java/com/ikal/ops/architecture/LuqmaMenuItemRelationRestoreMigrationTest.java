package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Guards the forward repair for catalogue relationships lost during the V207 cut-over. */
@Tag("unit")
class LuqmaMenuItemRelationRestoreMigrationTest {

    private static final Path MIGRATION = Path.of(
            "src", "main", "resources", "db", "migration",
            "V229__restore_luqma_menu_item_catalog_relations.sql");

    @Test
    void shouldMapEveryLegacySourcePositionAndRejectUnexpectedNames() throws IOException {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("source_id BETWEEN 1 AND 73")
                .contains("legacy_count <> 73")
                .contains("Mapped % of % legacy Luqma catalogue items")
                .contains("Refusing to restore % Luqma item mappings with unexpected names")
                .contains("Seafood Sandw.")
                .contains("Seafood Sandwich");
    }

    @Test
    void shouldRestoreCatalogueEnrichmentAndOrderingRelationships() throws IOException {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("image_file_id = COALESCE(new_item.image_file_id, old_item.image_file_id)")
                .contains("calories_kcal = COALESCE(new_item.calories_kcal, old_item.calories_kcal)")
                .contains("INSERT INTO menu_item_prices")
                .contains("INSERT INTO branch_availabilities")
                .contains("INSERT INTO menu_item_modifier_groups")
                .contains("INSERT INTO menu_item_specification_groups")
                .contains("INSERT INTO item_specifications")
                .contains("INSERT INTO item_specification_options")
                .contains("INSERT INTO combo_groups")
                .contains("INSERT INTO combo_choices")
                .contains("UPDATE public_offers");
    }

    @Test
    void shouldNotRewriteHistoricalOrdersRatingsOrComments() throws IOException {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql)
                .doesNotContain("UPDATE order_items")
                .doesNotContain("UPDATE customer_ratings")
                .doesNotContain("UPDATE customer_comments");
    }
}
