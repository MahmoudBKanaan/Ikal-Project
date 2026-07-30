package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Ensure all existing foreign keys remain valid after migration.
 *
 * <p>SKB §34 / Migration Policy expand–contract — V27/V28 must not orphan FK children, drop
 * existing FK constraints, or backfill with invented parent ids.
 */
@Tag("unit")
class ExistingForeignKeysRemainValidAfterMigrationTest {

    private static final Path MIGRATION_DIR =
            Path.of("src", "main", "resources", "db", "migration");
    private static final Path V27 = MIGRATION_DIR.resolve("V27__align_schema_with_skb_v3.sql");
    private static final Path V28 =
            MIGRATION_DIR.resolve("V28__migrate_legal_entity_brand_relationships_safely.sql");
    private static final Path V1 = MIGRATION_DIR.resolve("V1__create_foundation_tables.sql");
    private static final Path V23 =
            MIGRATION_DIR.resolve("V23__create_outlets_kitchens_and_brand_kitchens.sql");
    private static final Path MIGRATION_POLICY = Path.of("docs", "database", "MIGRATION_POLICY.md");
    private static final Path CONSTRAINTS_STRATEGY =
            Path.of("docs", "database", "DATABASE_CONSTRAINTS_STRATEGY.md");
    private static final Path LEGALENTITY_README = Path.of("docs", "modules", "legalentity", "README.md");

    @Test
    void should_documentEnsureAllExistingForeignKeysRemainValidAfterMigration() throws IOException {
        String v27 = Files.readString(V27, StandardCharsets.UTF_8);
        String v28 = Files.readString(V28, StandardCharsets.UTF_8);
        String policy = Files.readString(MIGRATION_POLICY, StandardCharsets.UTF_8);
        String constraints = Files.readString(CONSTRAINTS_STRATEGY, StandardCharsets.UTF_8);
        String readme = Files.readString(LEGALENTITY_README, StandardCharsets.UTF_8);

        assertThat(v27).contains("Ensure all existing foreign keys remain valid after migration");
        assertThat(v28).contains("Ensure all existing foreign keys remain valid after migration");
        assertThat(policy).contains("Ensure all existing foreign keys remain valid after migration");
        assertThat(constraints).contains("Ensure all existing foreign keys remain valid after migration");
        assertThat(readme).contains("Ensure all existing foreign keys remain valid after migration");
    }

    @Test
    void v27_preservesExistingFksAndAddsBrandLeFkOnlyAfterValidBackfill() throws IOException {
        String sql = Files.readString(V27, StandardCharsets.UTF_8);
        String normalized = collapseWhitespace(sql);

        // No destructive FK/parent operations.
        assertThat(executableSql(sql).toLowerCase(Locale.ROOT))
                .doesNotContain("drop constraint")
                .doesNotContain("drop table")
                .doesNotContain("truncate")
                .doesNotContain("delete from");

        // Backfill sources only existing legal_entities rows.
        assertThat(sql)
                .contains("FROM legal_entities le")
                .contains("le.id AS legal_entity_id")
                .contains("UPDATE brands b")
                .contains("SET legal_entity_id = mapped.legal_entity_id");

        // New FK added after backfill; points at legal_entities(id).
        int backfill = normalized.indexOf("update brands b set legal_entity_id");
        int addFk = normalized.indexOf("add constraint fk_brands_legal_entity");
        assertThat(backfill).isGreaterThanOrEqualTo(0);
        assertThat(addFk).isGreaterThanOrEqualTo(0);
        assertThat(backfill)
                .as("Backfill from valid LE ids must precede ADD CONSTRAINT fk_brands_legal_entity")
                .isLessThan(addFk);

        assertThat(sql)
                .contains("FOREIGN KEY (legal_entity_id) REFERENCES legal_entities (id)")
                .contains("fk_brands_legal_entity");

        // Relaxing NOT NULL does not drop FK columns or constraints.
        assertThat(sql)
                .contains("ALTER COLUMN brand_id DROP NOT NULL")
                .contains("ALTER COLUMN legal_entity_id DROP NOT NULL")
                .doesNotContain("DROP COLUMN");
    }

    @Test
    void v28_dataOnlyBackfillKeepsForeignKeysValid() throws IOException {
        String sql = Files.readString(V28, StandardCharsets.UTF_8);

        assertThat(executableSql(sql).toLowerCase(Locale.ROOT))
                .doesNotContain("drop constraint")
                .doesNotContain("drop table")
                .doesNotContain("drop column")
                .doesNotContain("truncate")
                .doesNotContain("delete from");

        // Brand LE only from legal_entities.id; never invent UUIDs.
        assertThat(sql)
                .contains("FROM legal_entities le")
                .contains("le.id AS legal_entity_id")
                .contains("AND b.legal_entity_id IS NULL");

        // Outlet LE only copies brands.legal_entity_id (already FK-valid or null).
        assertThat(sql)
                .contains("UPDATE outlets o")
                .contains("SET legal_entity_id = b.legal_entity_id")
                .contains("FROM brands b")
                .contains("o.brand_id = b.id")
                .contains("b.legal_entity_id IS NOT NULL")
                .contains("already FK-valid");
    }

    @Test
    void foundationAndOutletMigrationsDefineBaselineForeignKeysThatMustRemain() throws IOException {
        String v1 = Files.readString(V1, StandardCharsets.UTF_8);
        String v23 = Files.readString(V23, StandardCharsets.UTF_8);

        // Baseline FKs that V27/V28 must not remove.
        assertThat(v1)
                .contains("REFERENCES ikal_companies(id)")
                .contains("brand_id UUID NOT NULL REFERENCES brands(id)");

        assertThat(v23)
                .contains("legal_entity_id UUID NOT NULL REFERENCES legal_entities(id)")
                .contains("brand_id UUID NOT NULL REFERENCES brands(id)")
                .contains("outlet_id UUID NOT NULL REFERENCES outlets(id)")
                .contains("kitchen_id UUID NOT NULL REFERENCES kitchens(id)");
    }

    @Test
    void skbV3AlignmentMigrationsDoNotDropAnyForeignKeyConstraints() throws IOException {
        for (Path migration : List.of(V27, V28)) {
            String sql = executableSql(Files.readString(migration, StandardCharsets.UTF_8))
                    .toLowerCase(Locale.ROOT);
            assertThat(sql)
                    .as("%s must not drop FK constraints", migration.getFileName())
                    .doesNotContain("drop constraint")
                    .doesNotContain("drop foreign key");
        }
    }

    @Test
    void allFlywayMigrationsAvoidOrphaningParentDeletesInSkbAlignmentRange() throws IOException {
        // Guard V27–V28 specifically; broader suite may have controlled seed deletes elsewhere.
        try (Stream<Path> paths = Files.list(MIGRATION_DIR)) {
            List<Path> skbAlignment = paths
                    .filter(path -> {
                        String name = path.getFileName().toString();
                        return name.startsWith("V27") || name.startsWith("V28");
                    })
                    .sorted()
                    .toList();

            assertThat(skbAlignment).hasSize(2);
            for (Path path : skbAlignment) {
                String sql = Files.readString(path, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
                assertThat(sql)
                        .as("%s must not delete parent tables that would invalidate FKs", path.getFileName())
                        .doesNotContain("delete from brands")
                        .doesNotContain("delete from legal_entities")
                        .doesNotContain("delete from outlets")
                        .doesNotContain("delete from ikal_companies")
                        .doesNotContain("truncate table");
            }
        }
    }

    private static String collapseWhitespace(String value) {
        return value.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
    }

    private static String executableSql(String value) {
        return value.replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("(?m)--.*$", " ");
    }
}
