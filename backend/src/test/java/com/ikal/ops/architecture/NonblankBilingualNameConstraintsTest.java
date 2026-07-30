package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add database constraints for nonblank bilingual names.
 *
 * <p>SKB §8.3 / §34 — required AR/EN name columns reject blank and whitespace-only values via
 * {@code CHECK (btrim(...) <> '')}.
 */
@Tag("unit")
class NonblankBilingualNameConstraintsTest {

    private static final Path MIGRATION_DIR =
            Path.of("src", "main", "resources", "db", "migration");
    private static final Path V3 =
            MIGRATION_DIR.resolve("V3__add_foundation_database_constraints.sql");
    private static final Path V23 =
            MIGRATION_DIR.resolve("V23__create_outlets_kitchens_and_brand_kitchens.sql");
    private static final Path V26 =
            MIGRATION_DIR.resolve("V26__align_legal_entities_with_knowledge_base.sql");
    private static final Path V29 =
            MIGRATION_DIR.resolve("V29__add_nonblank_bilingual_name_constraints.sql");
    private static final Path CONSTRAINTS_STRATEGY =
            Path.of("docs", "database", "DATABASE_CONSTRAINTS_STRATEGY.md");
    private static final Path MIGRATION_POLICY = Path.of("docs", "database", "MIGRATION_POLICY.md");

    @Test
    void should_shipV29NonblankBilingualNameConstraintsMigration() throws IOException {
        String sql = Files.readString(V29, StandardCharsets.UTF_8);

        assertThat(V29).exists().isRegularFile();
        assertThat(sql)
                .contains("Add database constraints for nonblank bilingual names")
                .contains("ck_roles_name_ar_not_blank")
                .contains("ck_access_scopes_name_ar_not_blank")
                .contains("name_ar IS NULL OR btrim(name_ar) <> ''")
                .contains("COMMENT ON CONSTRAINT ck_brands_name_en_not_blank")
                .contains("COMMENT ON CONSTRAINT ck_brands_name_ar_not_blank")
                .contains("COMMENT ON CONSTRAINT ck_legal_entities_legal_name_ar_not_blank");
    }

    @Test
    void foundationAndOrgMigrationsDefineNonblankBilingualNameChecks() throws IOException {
        String allSql = readAllMigrationSql();
        String v3 = Files.readString(V3, StandardCharsets.UTF_8);
        String v23 = Files.readString(V23, StandardCharsets.UTF_8);
        String v26 = Files.readString(V26, StandardCharsets.UTF_8);

        assertThat(v3)
                .contains("Add database constraints for nonblank bilingual names")
                .contains("ck_ikal_companies_name_en_not_blank")
                .contains("ck_ikal_companies_name_ar_not_blank")
                .contains("ck_brands_name_en_not_blank")
                .contains("ck_brands_name_ar_not_blank")
                .contains("ck_legal_entities_legal_name_en_not_blank")
                .contains("CHECK (btrim(name_en) <> '')")
                .contains("CHECK (btrim(name_ar) <> '')");

        assertThat(v23)
                .contains("ck_outlets_name_en_not_blank")
                .contains("ck_outlets_name_ar_not_blank")
                .contains("ck_kitchens_name_en_not_blank")
                .contains("ck_kitchens_name_ar_not_blank");

        assertThat(v26)
                .contains("ck_legal_entities_legal_name_ar_not_blank")
                .contains("CHECK (btrim(legal_name_ar) <> '')");

        assertThat(allSql)
                .contains("ck_departments_name_en_not_blank")
                .contains("ck_departments_name_ar_not_blank")
                .contains("ck_cost_centers_name_en_not_blank")
                .contains("ck_cost_centers_name_ar_not_blank")
                .contains("ck_roles_name_en_not_blank")
                .contains("ck_roles_name_ar_not_blank")
                .contains("ck_access_scopes_name_en_not_blank")
                .contains("ck_access_scopes_name_ar_not_blank");
    }

    @Test
    void should_documentNonblankBilingualNameConstraints() throws IOException {
        String strategy = Files.readString(CONSTRAINTS_STRATEGY, StandardCharsets.UTF_8);
        String policy = Files.readString(MIGRATION_POLICY, StandardCharsets.UTF_8);

        assertThat(strategy)
                .contains("Add database constraints for nonblank bilingual names")
                .contains("btrim(<column>) <> ''")
                .contains("ck_<table>_<column>_not_blank")
                .contains("V29");

        assertThat(policy)
                .contains("Add database constraints for nonblank bilingual names")
                .contains("V29__add_nonblank_bilingual_name_constraints.sql");
    }

    @Test
    void nonblankChecksUseBtrimNotOnlyNotNull() throws IOException {
        String v3 = Files.readString(V3, StandardCharsets.UTF_8);
        String v29 = Files.readString(V29, StandardCharsets.UTF_8);

        // Whitespace-only values must fail (btrim), not merely NULL rejection.
        assertThat(v3).contains("btrim(name_en)").contains("btrim(name_ar)");
        assertThat(v29).contains("btrim(name_ar)");
    }

    private static String readAllMigrationSql() throws IOException {
        try (Stream<Path> files = Files.list(MIGRATION_DIR)) {
            return files.filter(path -> path.getFileName().toString().endsWith(".sql"))
                    .sorted()
                    .map(path -> {
                        try {
                            return Files.readString(path, StandardCharsets.UTF_8);
                        } catch (IOException exception) {
                            throw new IllegalStateException(exception);
                        }
                    })
                    .collect(Collectors.joining("\n"));
        }
    }
}
