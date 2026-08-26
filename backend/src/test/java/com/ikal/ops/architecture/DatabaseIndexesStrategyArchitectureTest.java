package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class DatabaseIndexesStrategyArchitectureTest {

    private static final Path MIGRATION_DIR = Path.of("src/main/resources/db/migration");
    private static final Pattern INDEX_NAME = Pattern.compile(
            "CREATE\\s+INDEX\\s+(?:IF\\s+NOT\\s+EXISTS\\s+)?([a-zA-Z0-9_]+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern KB_INDEX_NAME = Pattern.compile("ix_[a-z][a-z0-9_]*");
    private static final Set<String> REVIEWED_LEGACY_INDEX_NAMES =
            Set.of("idx_audit_events_company_correlation_created");

    @Test
    void migrationIndexesUseKnowledgeBaseNamingConvention() throws IOException {
        String migrationSql = readAllMigrationSql();
        var matcher = INDEX_NAME.matcher(migrationSql);
        int indexCount = 0;

        while (matcher.find()) {
            indexCount++;
            String name = matcher.group(1);
            assertThat(KB_INDEX_NAME.matcher(name).matches()
                    || REVIEWED_LEGACY_INDEX_NAMES.contains(name))
                    .as("Database indexes must use ix_<table>_<column_or_rule>")
                    .isTrue();
        }

        assertThat(indexCount).isGreaterThanOrEqualTo(10);
    }

    @Test
    void foundationMigrationsDefineRequiredAccessPatternIndexes() throws IOException {
        String migrationSql = readAllMigrationSql();

        assertThat(migrationSql)
                .contains("CREATE INDEX ix_brands_ikal_company_id ON brands (ikal_company_id)")
                .contains("CREATE INDEX ix_legal_entities_ikal_company_id ON legal_entities (ikal_company_id)")
                .contains("CREATE INDEX ix_legal_entities_brand_id ON legal_entities (brand_id)")
                // Add indexes for brands.legal_entity_id (SKB v3 V27)
                .contains("CREATE INDEX IF NOT EXISTS ix_brands_legal_entity_id ON brands (legal_entity_id)")
                // Add indexes for outlets.legal_entity_id (SKB v3 V23 + V27)
                .contains("CREATE INDEX ix_outlets_legal_entity_id ON outlets (legal_entity_id)")
                .contains("CREATE INDEX IF NOT EXISTS ix_outlets_legal_entity_id ON outlets (legal_entity_id)")
                .contains("CREATE INDEX ix_brands_status ON brands (status)")
                .contains("CREATE INDEX ix_legal_entities_status ON legal_entities (status)")
                .contains("CREATE INDEX ix_audit_events_ikal_company_id_created_at")
                .contains("CREATE INDEX ix_audit_events_actor_user_id_created_at")
                .contains("CREATE INDEX ix_audit_events_request_id ON audit_events (request_id)")
                .contains("CREATE INDEX ix_ikal_companies_deleted_at ON ikal_companies (deleted_at)")
                // Add indexes on normalized search columns (SKB §8.6 / V38)
                .contains("ix_brands_normalized_search_text")
                .contains("ix_app_users_normalized_search_text")
                .contains("ix_app_users_normalized_phone_search_text");
    }

    private static String readAllMigrationSql() throws IOException {
        try (Stream<Path> files = Files.list(MIGRATION_DIR)) {
            return files.filter(path -> path.getFileName().toString().endsWith(".sql"))
                    .sorted()
                    .map(DatabaseIndexesStrategyArchitectureTest::readString)
                    .collect(Collectors.joining(System.lineSeparator()));
        }
    }

    private static String readString(Path path) {
        try {
            return Files.readString(path);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to read migration " + path, exception);
        }
    }
}
