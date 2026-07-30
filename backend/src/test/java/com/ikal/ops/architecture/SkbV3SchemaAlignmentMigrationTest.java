package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Create a new Flyway migration to align the existing schema with SKB v3.
 *
 * <p>SKB §1.3 / §18 / §34 / Migration Policy — expand → backfill → relax without destroying data.
 */
@Tag("unit")
class SkbV3SchemaAlignmentMigrationTest {

    private static final Path MIGRATION =
            Path.of("src", "main", "resources", "db", "migration", "V27__align_schema_with_skb_v3.sql");
    private static final Path BRAND = Path.of("src", "main", "java", "com", "ikal", "ops", "brand", "domain", "Brand.java");
    private static final Path LEGAL_ENTITY = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "legalentity", "domain", "LegalEntity.java");
    private static final Path OUTLET =
            Path.of("src", "main", "java", "com", "ikal", "ops", "outlet", "domain", "Outlet.java");
    private static final Path MIGRATION_POLICY = Path.of("docs", "database", "MIGRATION_POLICY.md");

    @Test
    void should_shipFlywayMigrationAligningSchemaWithSkbV3() throws IOException {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(MIGRATION).exists().isRegularFile();
        assertThat(sql)
                .contains("Create a new Flyway migration to align the existing schema with SKB v3")
                .contains("LegalEntity is not equal to Brand")
                .contains("brands")
                .contains("legal_entity_id")
                .contains("legal_entities")
                .contains("brand_id DROP NOT NULL")
                .contains("outlets")
                .contains("legal_entity_id DROP NOT NULL")
                .contains("fk_brands_legal_entity")
                .contains("ix_brands_legal_entity_id")
                .contains("UPDATE brands")
                .contains("DISTINCT ON");
    }

    @Test
    void should_preserveProductionDataInSkbV3AlignmentMigration() throws IOException {
        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("Data preservation")
                .contains("No DROP of columns or tables")
                .contains("Ensure all existing foreign keys remain valid after migration")
                .doesNotContain("DROP COLUMN")
                .doesNotContain("DROP TABLE")
                .doesNotContain("DROP CONSTRAINT")
                .doesNotContain("TRUNCATE TABLE")
                .doesNotContain("DELETE FROM brands")
                .doesNotContain("DELETE FROM legal_entities")
                .doesNotContain("DELETE FROM outlets");
    }

    @Test
    void should_alignDomainMappingsWithSkbV3Schema() throws IOException {
        String brand = Files.readString(BRAND, StandardCharsets.UTF_8);
        String legalEntity = Files.readString(LEGAL_ENTITY, StandardCharsets.UTF_8);
        String outlet = Files.readString(OUTLET, StandardCharsets.UTF_8);

        assertThat(brand)
                .contains("legal_entity_id")
                .contains("legalEntityId")
                .contains("assignLegalEntity")
                .contains("Ensure a brand can exist without legal entity data")
                .contains("Ensure one legal entity can own multiple brands");

        assertThat(legalEntity)
                .contains("brand_id")
                .contains("Ensure one legal entity can own multiple brands")
                .contains("nullable = true")
                .doesNotContain("nullable = false, updatable = false");

        assertThat(outlet)
                .contains("legal_entity_id")
                .contains("Ensure an outlet can exist without legal entity data")
                .contains("V27");
    }

    @Test
    void should_documentSkbV3AlignmentMigrationInMigrationPolicy() throws IOException {
        String policy = Files.readString(MIGRATION_POLICY, StandardCharsets.UTF_8);

        assertThat(policy)
                .contains("V27__align_schema_with_skb_v3.sql")
                .contains("Create a new Flyway migration to align the existing schema with SKB v3")
                .contains("brands.legal_entity_id")
                .contains("legal_entities.brand_id");
    }
}
