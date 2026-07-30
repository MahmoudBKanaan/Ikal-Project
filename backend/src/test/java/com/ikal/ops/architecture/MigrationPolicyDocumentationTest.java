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
 * Guards presence and core content of {@code docs/database/MIGRATION_POLICY.md}.
 */
@Tag("unit")
class MigrationPolicyDocumentationTest {

    private static final Path MIGRATION_POLICY = Path.of("docs", "database", "MIGRATION_POLICY.md");
    private static final Path SKB_V3_ALIGNMENT = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");
    private static final Path MIGRATION_DIR = Path.of("src", "main", "resources", "db", "migration");

    @Test
    void should_addMigrationPolicyDocumentUnderDocsDatabase() throws IOException {
        assertThat(MIGRATION_POLICY)
                .as("MIGRATION_POLICY.md must exist at docs/database/MIGRATION_POLICY.md")
                .exists()
                .isRegularFile();

        String content = Files.readString(MIGRATION_POLICY, StandardCharsets.UTF_8);

        assertThat(content)
                .as("Migration policy must identify itself")
                .contains("Migration Policy")
                .containsIgnoringCase("purpose");

        assertThat(content.length())
                .as("Migration policy must be a substantive document, not an empty stub")
                .isGreaterThan(500);
    }

    @Test
    void should_declareFutureSchemaChangesMustPreserveProductionData() throws IOException {
        String content = Files.readString(MIGRATION_POLICY, StandardCharsets.UTF_8);
        String normalized = content.toLowerCase(Locale.ROOT);

        assertThat(content)
                .as("Migration policy must include a Mandatory statement section")
                .contains("## Mandatory statement");

        assertThat(normalized)
                .as("Migration policy must state that future schema changes must preserve production data")
                .contains("future schema changes must preserve production data");

        assertThat(normalized)
                .as("Policy must mark production-data preservation as active and flyway-based")
                .contains("**preserve production data**")
                .contains("flyway")
                .contains("**forward-only**")
                .contains("**active** migration policy");
    }

    @Test
    void should_documentCoreMigrationRulesM001ThroughM008() throws IOException {
        String content = Files.readString(MIGRATION_POLICY, StandardCharsets.UTF_8);

        assertThat(content)
                .as("Migration policy must define numbered core rules for production-safe evolution")
                .contains("### M-001 — Preserve production data")
                .contains("### M-002 — Flyway is schema truth")
                .contains("### M-003 — Forward-only shared migrations")
                .contains("### M-004 — Additive-first schema changes")
                .contains("### M-005 — No destructive shortcuts")
                .contains("### M-006 — Backups before production migrate")
                .contains("### M-007 — Data migrations are first-class")
                .contains("### M-008 — Seeds must not destroy production facts");

        String normalized = content.toLowerCase(Locale.ROOT);

        assertThat(normalized)
                .as("Core rules must ban editing applied history and destructive shortcuts")
                .contains("do not edit it")
                .contains("do **not** `drop table`")
                .contains("do **not** `truncate`")
                .contains("primary keys (uuids) are never regenerated");
    }

    @Test
    void should_documentExpandContractPatternAndReviewChecklist() throws IOException {
        String content = Files.readString(MIGRATION_POLICY, StandardCharsets.UTF_8);
        String normalized = content.toLowerCase(Locale.ROOT);

        assertThat(content)
                .as("Migration policy must require expand-contract for breaking changes")
                .contains("## Expand–contract pattern (required for breaking changes)");

        assertThat(normalized)
                .as("Expand-contract phases must be documented")
                .contains("expand")
                .contains("migrate data")
                .contains("switch app")
                .contains("contract");

        assertThat(content)
                .as("Migration policy must include a PR review checklist")
                .contains("## Review checklist (every migration PR)");

        assertThat(normalized)
                .as("Checklist must require production rows remain queryable and no unexpected drops")
                .contains("production rows remain queryable after migrate")
                .contains("no unexpected `drop`")
                .contains("backfill exists before `not null`");
    }

    @Test
    void should_linkMigrationPolicyFromSkbAlignmentAndReferenceMigrationDirectory() throws IOException {
        String alignment = Files.readString(SKB_V3_ALIGNMENT, StandardCharsets.UTF_8);
        String policy = Files.readString(MIGRATION_POLICY, StandardCharsets.UTF_8);

        assertThat(alignment)
                .as("SKB alignment map must discover the migration policy document")
                .contains("MIGRATION_POLICY.md");

        assertThat(alignment.toLowerCase(Locale.ROOT))
                .as("Alignment map must restate that future schema changes must preserve production data")
                .contains("preserve production data");

        assertThat(policy)
                .as("Migration policy must point at the Flyway migration directory path")
                .contains("src/main/resources/db/migration");

        assertThat(MIGRATION_DIR)
                .as("Referenced Flyway migration directory must exist")
                .exists()
                .isDirectory();
    }
}
