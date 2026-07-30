package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add indexes for {@code brands.legal_entity_id}.
 *
 * <p>SKB §34 — brand / legal-entity scope indexes; supports multi-brand ownership lookups without a
 * unique constraint on the column.
 */
@Tag("unit")
class BrandsLegalEntityIdIndexesTest {

    private static final Path V27 =
            Path.of("src", "main", "resources", "db", "migration", "V27__align_schema_with_skb_v3.sql");
    private static final Path INDEXES_STRATEGY = Path.of("docs", "database", "DATABASE_INDEXES_STRATEGY.md");
    private static final Path MIGRATION_POLICY = Path.of("docs", "database", "MIGRATION_POLICY.md");
    private static final Path BRAND_README = Path.of("docs", "modules", "brand", "README.md");
    private static final Path SKB_ALIGNMENT = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");

    @Test
    void should_addIndexesForBrandsLegalEntityIdInSchema() throws IOException {
        String v27 = Files.readString(V27, StandardCharsets.UTF_8);

        assertThat(v27)
                .contains("Add indexes for brands.legal_entity_id")
                .contains("CREATE INDEX IF NOT EXISTS ix_brands_legal_entity_id ON brands (legal_entity_id)")
                .contains("fk_brands_legal_entity");

        // Index must not be unique (one LE owns many brands).
        String executableSql = v27.replaceAll("(?m)--.*$", "").toLowerCase(Locale.ROOT);
        assertThat(executableSql)
                .doesNotContain("unique index")
                .doesNotContain("create unique index")
                .doesNotContain("uq_brands_legal_entity");
    }

    @Test
    void should_documentAddIndexesForBrandsLegalEntityId() throws IOException {
        String indexes = Files.readString(INDEXES_STRATEGY, StandardCharsets.UTF_8);
        String policy = Files.readString(MIGRATION_POLICY, StandardCharsets.UTF_8);
        String readme = Files.readString(BRAND_README, StandardCharsets.UTF_8);
        String alignment = Files.readString(SKB_ALIGNMENT, StandardCharsets.UTF_8);

        assertThat(indexes)
                .contains("Add indexes for `brands.legal_entity_id`")
                .contains("ix_brands_legal_entity_id")
                .contains("CREATE INDEX IF NOT EXISTS ix_brands_legal_entity_id ON brands (legal_entity_id)");

        assertThat(policy)
                .contains("Add indexes for `brands.legal_entity_id`")
                .contains("ix_brands_legal_entity_id");

        assertThat(readme)
                .contains("Add indexes for `brands.legal_entity_id`")
                .contains("ix_brands_legal_entity_id");

        assertThat(alignment)
                .contains("Add indexes for `brands.legal_entity_id`")
                .contains("ix_brands_legal_entity_id");
    }

    @Test
    void indexNameFollowsIkalConventionAndTargetsLegalEntityIdColumn() throws IOException {
        String v27 = Files.readString(V27, StandardCharsets.UTF_8);

        // Naming: ix_<table>_<column>
        assertThat(v27).containsPattern("(?i)CREATE\\s+INDEX\\s+IF\\s+NOT\\s+EXISTS\\s+ix_brands_legal_entity_id\\s+ON\\s+brands\\s*\\(\\s*legal_entity_id\\s*\\)");
    }
}
