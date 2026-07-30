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
 * Guards SKB rule: Migrate existing legal entity relationships safely before removing or relaxing
 * {@code legal_entities.brand_id}.
 *
 * <p>SKB §1.3 / §18.2 / Migration Policy M-007 — expand → <strong>migrate data</strong> → relax →
 * later contract.
 */
@Tag("unit")
class LegalEntityRelationshipSafeMigrationTest {

    private static final Path V27 =
            Path.of("src", "main", "resources", "db", "migration", "V27__align_schema_with_skb_v3.sql");
    private static final Path V28 = Path.of(
            "src",
            "main",
            "resources",
            "db",
            "migration",
            "V28__migrate_legal_entity_brand_relationships_safely.sql");
    private static final Path MIGRATION_POLICY = Path.of("docs", "database", "MIGRATION_POLICY.md");
    private static final Path LEGALENTITY_README = Path.of("docs", "modules", "legalentity", "README.md");

    @Test
    void should_shipV28SafeRelationshipMigration() throws IOException {
        String sql = Files.readString(V28, StandardCharsets.UTF_8);

        assertThat(V28).exists().isRegularFile();
        assertThat(sql)
                .contains("Migrate existing legal entity relationships safely")
                .contains("before removing or")
                .contains("relaxing legal_entities.brand_id")
                .contains("legal_entities.brand_id")
                .contains("UPDATE brands b")
                .contains("SET legal_entity_id = mapped.legal_entity_id")
                .contains("b.legal_entity_id IS NULL")
                .contains("deleted_at IS NULL")
                .contains("DISTINCT ON (le.brand_id)")
                .contains("UPDATE outlets o")
                .contains("Never overwrite")
                .contains("Ensure all existing foreign keys remain valid after migration");
        assertThat(executableSql(sql))
                .doesNotContain("DROP COLUMN brand_id")
                .doesNotContain("DROP TABLE")
                .doesNotContain("TRUNCATE")
                .doesNotContain("DELETE FROM brands")
                .doesNotContain("DELETE FROM legal_entities");
    }

    @Test
    void v27_backfillsBrandLegalEntityIdBeforeRelaxingBrandIdNotNull() throws IOException {
        // Migrate existing relationships safely **before** relaxing legal_entities.brand_id.
        String sql = Files.readString(V27, StandardCharsets.UTF_8);
        String normalized = collapseWhitespace(sql);

        int backfillIndex = normalized.indexOf("update brands b set legal_entity_id");
        int relaxBrandIdIndex = normalized.indexOf("alter column brand_id drop not null");

        assertThat(backfillIndex)
                .as("V27 must backfill brands.legal_entity_id from legacy LE.brand_id")
                .isGreaterThanOrEqualTo(0);
        assertThat(relaxBrandIdIndex)
                .as("V27 must relax legal_entities.brand_id NOT NULL")
                .isGreaterThanOrEqualTo(0);
        assertThat(backfillIndex)
                .as("Data migration (UPDATE brands) must run before DROP NOT NULL on brand_id")
                .isLessThan(relaxBrandIdIndex);
    }

    @Test
    void v28_neverOverwritesExistingBrandLegalEntityLinks() throws IOException {
        String sql = Files.readString(V28, StandardCharsets.UTF_8);

        // Every brand UPDATE must guard with legal_entity_id IS NULL
        assertThat(sql)
                .contains("AND b.legal_entity_id IS NULL")
                .contains("Never overwrite an existing brands.legal_entity_id")
                .contains("Only fill brands.legal_entity_id when it is still NULL");
    }

    @Test
    void v28_prefersActiveLegalEntitiesThenFallsBack() throws IOException {
        String sql = Files.readString(V28, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("Primary pass: active (non-deleted) legal entities")
                .contains("Fallback pass")
                .contains("CASE WHEN le.deleted_at IS NULL THEN 0 ELSE 1 END");
    }

    @Test
    void should_documentSafeRelationshipMigrationInPolicyAndModuleReadme() throws IOException {
        String policy = Files.readString(MIGRATION_POLICY, StandardCharsets.UTF_8);
        String readme = Files.readString(LEGALENTITY_README, StandardCharsets.UTF_8);

        assertThat(policy)
                .contains("V28__migrate_legal_entity_brand_relationships_safely.sql")
                .contains(
                        "Migrate existing legal entity relationships safely before removing or relaxing")
                .contains("brands.legal_entity_id");

        assertThat(readme)
                .contains("Migrate existing legal entity relationships safely")
                .contains("V28")
                .contains("brands.legal_entity_id");
    }

    @Test
    void v27AndV28_preserveLegacyBrandIdValuesForDualRead() throws IOException {
        String v27 = Files.readString(V27, StandardCharsets.UTF_8);
        String v28 = Files.readString(V28, StandardCharsets.UTF_8);

        assertThat(v27)
                .contains("Existing legal_entities.brand_id values retained")
                .doesNotContain("SET brand_id = NULL");
        assertThat(v28)
                .contains("Leave legal_entities.brand_id values intact")
                .doesNotContain("SET brand_id = NULL")
                .doesNotContain("UPDATE legal_entities");
    }

    private static String collapseWhitespace(String sql) {
        return sql.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
    }

    private static String executableSql(String sql) {
        return sql.replaceAll("(?s)/\\*.*?\\*/", " ")
                .replaceAll("(?m)--.*$", " ");
    }
}
