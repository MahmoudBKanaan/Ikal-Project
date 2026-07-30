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
 * Guards SKB rule: Add indexes for {@code outlets.legal_entity_id}.
 *
 * <p>SKB §34 — outlet scope indexes; supports LE-scoped outlet lookups with optional (nullable)
 * legal entity linkage after V27.
 */
@Tag("unit")
class OutletsLegalEntityIdIndexesTest {

    private static final Path V23 = Path.of(
            "src",
            "main",
            "resources",
            "db",
            "migration",
            "V23__create_outlets_kitchens_and_brand_kitchens.sql");
    private static final Path V27 =
            Path.of("src", "main", "resources", "db", "migration", "V27__align_schema_with_skb_v3.sql");
    private static final Path INDEXES_STRATEGY = Path.of("docs", "database", "DATABASE_INDEXES_STRATEGY.md");
    private static final Path MIGRATION_POLICY = Path.of("docs", "database", "MIGRATION_POLICY.md");
    private static final Path OUTLET_README = Path.of("docs", "modules", "outlet", "README.md");
    private static final Path SKB_ALIGNMENT = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");

    @Test
    void should_addIndexesForOutletsLegalEntityIdInSchema() throws IOException {
        String v23 = Files.readString(V23, StandardCharsets.UTF_8);
        String v27 = Files.readString(V27, StandardCharsets.UTF_8);

        assertThat(v23)
                .contains("Add indexes for outlets.legal_entity_id")
                .contains("CREATE INDEX ix_outlets_legal_entity_id ON outlets (legal_entity_id)");

        assertThat(v27)
                .contains("Add indexes for outlets.legal_entity_id")
                .contains("CREATE INDEX IF NOT EXISTS ix_outlets_legal_entity_id ON outlets (legal_entity_id)");

        assertThat(v23.toLowerCase(Locale.ROOT))
                .doesNotContain("unique index")
                .doesNotContain("create unique index")
                .doesNotContain("uq_outlets_legal_entity");
        assertThat(v27.toLowerCase(Locale.ROOT))
                .doesNotContain("uq_outlets_legal_entity");
    }

    @Test
    void should_documentAddIndexesForOutletsLegalEntityId() throws IOException {
        String indexes = Files.readString(INDEXES_STRATEGY, StandardCharsets.UTF_8);
        String policy = Files.readString(MIGRATION_POLICY, StandardCharsets.UTF_8);
        String readme = Files.readString(OUTLET_README, StandardCharsets.UTF_8);
        String alignment = Files.readString(SKB_ALIGNMENT, StandardCharsets.UTF_8);

        assertThat(indexes)
                .contains("Add indexes for `outlets.legal_entity_id`")
                .contains("ix_outlets_legal_entity_id")
                .contains("CREATE INDEX ix_outlets_legal_entity_id ON outlets (legal_entity_id)");

        assertThat(policy)
                .contains("Add indexes for `outlets.legal_entity_id`")
                .contains("ix_outlets_legal_entity_id");

        assertThat(readme)
                .contains("Add indexes for `outlets.legal_entity_id`")
                .contains("ix_outlets_legal_entity_id");

        assertThat(alignment)
                .contains("Add indexes for `outlets.legal_entity_id`")
                .contains("ix_outlets_legal_entity_id");
    }

    @Test
    void indexNameFollowsIkalConventionAndTargetsLegalEntityIdColumn() throws IOException {
        String v23 = Files.readString(V23, StandardCharsets.UTF_8);
        String v27 = Files.readString(V27, StandardCharsets.UTF_8);

        assertThat(v23)
                .containsPattern(
                        "(?i)CREATE\\s+INDEX\\s+ix_outlets_legal_entity_id\\s+ON\\s+outlets\\s*\\(\\s*legal_entity_id\\s*\\)");
        assertThat(v27)
                .containsPattern(
                        "(?i)CREATE\\s+INDEX\\s+IF\\s+NOT\\s+EXISTS\\s+ix_outlets_legal_entity_id\\s+ON\\s+outlets\\s*\\(\\s*legal_entity_id\\s*\\)");
    }
}
