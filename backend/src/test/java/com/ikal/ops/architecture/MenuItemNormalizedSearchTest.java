package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.search.ArabicSearchNormalizer;
import com.ikal.ops.menu.domain.MenuItem;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MenuItemNormalizedSearchTest {
    private static final Path MIGRATION = Path.of(
            "src", "main", "resources", "db", "migration",
            "V84__add_menu_item_normalized_search_text.sql");

    @Test
    void normalizesArabicVariantsWithoutChangingDisplayText() {
        String originalArabic = "\u0625\u062f\u0627\u0645 \u0627\u0644\u062f\u062c\u0627\u062c";
        MenuItem item = new MenuItem(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                null,
                "Chicken stew",
                originalArabic,
                "Traditional stew",
                "\u0625\u062f\u0627\u0645 \u062a\u0642\u0644\u064a\u062f\u064a",
                null,
                15,
                null);

        assertThat(item.getDisplayNameAr()).isEqualTo(originalArabic);
        assertThat(item.getNormalizedSearchText())
                .contains(ArabicSearchNormalizer.normalizeForSearch("\u0627\u062f\u0627\u0645"));

        item.updateDisplay(
                "Updated stew",
                "\u0622\u062f\u0627\u0645 \u0645\u062d\u062f\u062b",
                "Updated description",
                "\u0648\u0635\u0641 \u0645\u062d\u062f\u062b",
                null);
        assertThat(item.getNormalizedSearchText())
                .contains(ArabicSearchNormalizer.normalizeForSearch("Updated stew"));
    }

    @Test
    void migrationBackfillsConstrainsAndIndexesTheSearchColumn() throws Exception {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("ADD COLUMN normalized_search_text TEXT")
                .contains("ikal_normalize_arabic_search")
                .contains("ALTER COLUMN normalized_search_text SET NOT NULL")
                .contains("ck_menu_items_normalized_search_text_not_blank")
                .contains("ix_menu_items_normalized_search_text")
                .contains("display fields remain unchanged");
    }
}
