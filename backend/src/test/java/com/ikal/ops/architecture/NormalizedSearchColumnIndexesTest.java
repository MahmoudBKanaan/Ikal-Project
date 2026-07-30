package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add indexes on normalized search columns.
 *
 * <p>SKB §8.6 / §34.7 — Arabic normalized search indexes where search is needed (V38).
 */
@Tag("unit")
class NormalizedSearchColumnIndexesTest {

    private static final Path MIGRATION_DIR =
            Path.of("src", "main", "resources", "db", "migration");
    private static final Path V37 = MIGRATION_DIR.resolve("V37__add_normalized_search_columns.sql");
    private static final Path V38 =
            MIGRATION_DIR.resolve("V38__add_indexes_on_normalized_search_columns.sql");
    private static final Path INDEXES_STRATEGY =
            Path.of("docs", "database", "DATABASE_INDEXES_STRATEGY.md");
    private static final Path MIGRATION_POLICY = Path.of("docs", "database", "MIGRATION_POLICY.md");
    private static final Path NAMING = Path.of("docs", "database", "DATABASE_NAMING_STANDARDS.md");

    private static final List<String> EXPECTED_INDEXES = List.of(
            "ix_brands_normalized_search_text",
            "ix_app_users_normalized_search_text",
            "ix_app_users_normalized_phone_search_text");

    @Test
    void should_shipV38IndexesOnNormalizedSearchColumns() throws IOException {
        String sql = Files.readString(V38, StandardCharsets.UTF_8);

        assertThat(V38).exists().isRegularFile();
        assertThat(sql)
                .contains("Add indexes on normalized search columns")
                .contains("CREATE INDEX IF NOT EXISTS")
                .contains("WHERE normalized_search_text IS NOT NULL")
                .contains("WHERE normalized_phone_search_text IS NOT NULL");

        for (String index : EXPECTED_INDEXES) {
            assertThat(sql).as("V38 must create %s", index).contains(index);
        }
    }

    @Test
    void indexesTargetColumnsIntroducedInV37() throws IOException {
        String v37 = Files.readString(V37, StandardCharsets.UTF_8);
        String v38 = Files.readString(V38, StandardCharsets.UTF_8);

        assertThat(v37)
                .contains("normalized_search_text")
                .contains("normalized_phone_search_text")
                .contains("ALTER TABLE brands")
                .contains("ALTER TABLE app_users");

        assertThat(v38)
                .contains("ON brands (normalized_search_text)")
                .contains("ON app_users (normalized_search_text)")
                .contains("ON app_users (normalized_phone_search_text)");
    }

    @Test
    void should_documentIndexesOnNormalizedSearchColumns() throws IOException {
        String indexes = Files.readString(INDEXES_STRATEGY, StandardCharsets.UTF_8);
        String policy = Files.readString(MIGRATION_POLICY, StandardCharsets.UTF_8);
        String naming = Files.readString(NAMING, StandardCharsets.UTF_8);

        assertThat(indexes)
                .contains("Add indexes on normalized search columns")
                .contains("V38__add_indexes_on_normalized_search_columns.sql")
                .contains("ix_brands_normalized_search_text")
                .contains("ix_app_users_normalized_phone_search_text");

        assertThat(policy)
                .contains("Add indexes on normalized search columns")
                .contains("V38__add_indexes_on_normalized_search_columns.sql");

        assertThat(naming)
                .contains("ix_<table>_normalized_search_text")
                .contains("V38");
    }

    @Test
    void v38IsIdempotentAndNonDestructive() throws IOException {
        String sql = Files.readString(V38, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("IF NOT EXISTS")
                .doesNotContain("DROP TABLE")
                .doesNotContain("DROP COLUMN")
                .doesNotContain("DROP INDEX")
                .doesNotContain("TRUNCATE")
                .doesNotContain("DELETE FROM");
    }
}
