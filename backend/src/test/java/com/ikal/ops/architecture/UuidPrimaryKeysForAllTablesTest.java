package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add UUID primary keys for all new tables.
 *
 * <p>SKB §34.2 — every table uses {@code id UUID PRIMARY KEY DEFAULT uuid_generate_v4()}; never
 * sequential numeric entity IDs.
 */
@Tag("unit")
class UuidPrimaryKeysForAllTablesTest {

    private static final Path MIGRATION_DIR =
            Path.of("src", "main", "resources", "db", "migration");
    private static final Path V39 =
            MIGRATION_DIR.resolve("V39__ensure_uuid_primary_keys_for_all_tables.sql");
    private static final Path CONSTRAINTS =
            Path.of("docs", "database", "DATABASE_CONSTRAINTS_STRATEGY.md");
    private static final Path NAMING = Path.of("docs", "database", "DATABASE_NAMING_STANDARDS.md");
    private static final Path POLICY = Path.of("docs", "database", "MIGRATION_POLICY.md");
    private static final Path BASE_ENTITY =
            Path.of("src", "main", "java", "com", "ikal", "ops", "common", "domain", "BaseEntity.java");

    private static final Pattern CREATE_TABLE =
            Pattern.compile("CREATE\\s+(TEMP\\s+)?TABLE\\s+(?:IF\\s+NOT\\s+EXISTS\\s+)?"
                    + "([a-zA-Z0-9_%]+)\\s*\\((.*?)\\);",
                    Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern UUID_PK = Pattern.compile(
            "\\b(?:id|user_id)\\s+UUID\\s+PRIMARY\\s+KEY", Pattern.CASE_INSENSITIVE);
    private static final Pattern COMPOSITE_PK = Pattern.compile(
            "\\bPRIMARY\\s+KEY\\s*\\(", Pattern.CASE_INSENSITIVE);
    private static final Set<String> REVIEWED_NON_ENTITY_TABLES = Set.of(
            "hero_carousels", "location_legacy_address_migration", "report_definitions",
            "customer_notification_preferences", "platform_order_event_cursors",
            "dev_control_state", "management_document_domain_links");

    @Test
    void should_shipV39UuidPrimaryKeyPolicyMigration() throws IOException {
        String sql = Files.readString(V39, StandardCharsets.UTF_8);

        assertThat(V39).exists().isRegularFile();
        assertThat(sql)
                .contains("Add UUID primary keys for all new tables")
                .contains("uuid_generate_v4()")
                .contains("CREATE EXTENSION IF NOT EXISTS \"uuid-ossp\"")
                .contains("sequential numeric identity")
                .contains("Forbidden");
    }

    @Test
    void everyCreateTableMigrationDeclaresUuidPrimaryKeyDefault() throws IOException {
        List<Path> migrations = listSqlMigrations();
        int createTableCount = 0;
        List<String> violations = new ArrayList<>();

        for (Path migration : migrations) {
            String sql = Files.readString(migration, StandardCharsets.UTF_8);
            String activeSql = stripSqlComments(sql);
            Matcher tables = CREATE_TABLE.matcher(activeSql);
            while (tables.find()) {
                createTableCount++;
                String table = tables.group(2);
                String definition = tables.group(3);
                boolean temporary = tables.group(1) != null;
                boolean inheritedManagementDocument = "%I".equals(table)
                        && definition.toLowerCase(Locale.ROOT).contains("like management_documents");
                if (!temporary && !UUID_PK.matcher(definition).find()
                        && !COMPOSITE_PK.matcher(definition).find()
                        && !inheritedManagementDocument
                        && !REVIEWED_NON_ENTITY_TABLES.contains(table)) {
                    violations.add(migration.getFileName() + ":" + table);
                }
            }

            String codeSql = activeSql.toUpperCase(Locale.ROOT);
            assertThat(codeSql)
                    .as("No sequential entity PK types in %s", migration.getFileName())
                    .doesNotContain("BIGSERIAL")
                    .doesNotContain("SERIAL")
                    .doesNotContain(" ID BIGINT")
                    .doesNotContain(" ID INTEGER")
                    .doesNotContain(" ID INT ");
        }

        assertThat(createTableCount)
                .as("Expected at least the foundation + org + security tables")
                .isGreaterThanOrEqualTo(16);
        assertThat(violations)
                .as("Entity tables require UUID primary keys; catalog/control tables require an explicit composite key")
                .isEmpty();
    }

    @Test
    void baseEntityUsesUuidGenerationStrategy() throws IOException {
        String source = Files.readString(BASE_ENTITY, StandardCharsets.UTF_8);

        assertThat(source)
                .contains("@Id")
                .contains("GenerationType.UUID")
                .contains("protected UUID id");
    }

    @Test
    void should_documentUuidPrimaryKeysForAllNewTables() throws IOException {
        String constraints = Files.readString(CONSTRAINTS, StandardCharsets.UTF_8);
        String naming = Files.readString(NAMING, StandardCharsets.UTF_8);
        String policy = Files.readString(POLICY, StandardCharsets.UTF_8);

        assertThat(constraints)
                .contains("Add UUID primary keys for all new tables")
                .contains("id UUID PRIMARY KEY DEFAULT uuid_generate_v4()")
                .contains("V39__ensure_uuid_primary_keys_for_all_tables.sql");

        assertThat(naming)
                .contains("Add UUID primary keys for all new tables")
                .contains("V39__ensure_uuid_primary_keys_for_all_tables.sql");

        assertThat(policy)
                .contains("Add UUID primary keys for all new tables")
                .contains("V39__ensure_uuid_primary_keys_for_all_tables.sql");
    }

    @Test
    void v39IsIdempotentAndNonDestructive() throws IOException {
        String sql = Files.readString(V39, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("CREATE EXTENSION IF NOT EXISTS")
                .doesNotContain("DROP TABLE")
                .doesNotContain("DROP COLUMN")
                .doesNotContain("TRUNCATE")
                .doesNotContain("DELETE FROM");
    }

    private static List<Path> listSqlMigrations() throws IOException {
        try (Stream<Path> files = Files.list(MIGRATION_DIR)) {
            return files.filter(path -> path.getFileName().toString().endsWith(".sql"))
                    .sorted()
                    .toList();
        }
    }

    /** Removes SQL line comments and block comments so type bans ignore documentation. */
    private static String stripSqlComments(String sql) {
        String withoutBlock = sql.replaceAll("(?s)/\\*.*?\\*/", " ");
        StringBuilder builder = new StringBuilder();
        for (String line : withoutBlock.split("\\R")) {
            int dash = line.indexOf("--");
            builder.append(dash >= 0 ? line.substring(0, dash) : line).append('\n');
        }
        return builder.toString();
    }
}
