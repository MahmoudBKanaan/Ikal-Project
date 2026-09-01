package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class MigrationNameSequenceTest {

    private static final Path MIGRATIONS = Path.of("src/main/resources/db/migration");
    private static final Path POLICY = Path.of("docs/database/MIGRATION_POLICY.md");
    private static final Pattern NAME = Pattern.compile("^V([1-9]\\d*)__([a-z][a-z0-9]*(?:_[a-z0-9]+)+)\\.sql$");
    private static final Set<String> ACTION_VERBS =
            Set.of("create", "add", "align", "constrain", "enforce", "ensure", "finalize",
                    "harden", "make", "migrate", "protect", "seed", "support", "activate",
                    "allow", "assign", "auto", "backend", "bind", "canonical", "complete",
                    "bootstrap", "customer", "cut", "dev", "expand", "fix", "forward", "grant", "guard",
                    "ifm", "link", "load", "localize", "notification", "onboarding", "operational",
                    "optimize", "organization", "polish", "prevent", "product", "reason",
                    "reconcile", "rename", "replace", "report", "restore", "restrict", "retain",
                    "set", "snapshot", "tighten");
    private static final Set<String> GENERIC_DESCRIPTIONS =
            Set.of("update", "fix", "changes", "migration", "schema", "misc");
    private static final Set<String> IMMUTABLE_PRE_POLICY_NAMES =
            Set.of("V248__carrier_management_and_auto_assignment.sql");

    @Test
    void migrationVersionsAreUniqueAndSequentialWithoutGaps() throws IOException {
        List<MigrationName> migrations = migrationNames();
        List<Integer> actualVersions = migrations.stream()
                .map(MigrationName::version)
                .sorted()
                .toList();
        List<Integer> expectedVersions =
                IntStream.rangeClosed(1, actualVersions.getLast()).boxed().toList();

        assertThat(migrations).isNotEmpty();
        assertThat(new HashSet<>(actualVersions))
                .as("Flyway migration version numbers must be unique")
                .hasSameSizeAs(actualVersions);
        assertThat(actualVersions)
                .as("Flyway migration versions must be continuous from V1 through V%d", actualVersions.getLast())
                .containsExactlyElementsOf(expectedVersions);
    }

    @Test
    void migrationFilenamesAreDescriptiveActionBasedSnakeCase() throws IOException {
        for (MigrationName migration : migrationNames()) {
            String description = migration.description();
            String action = description.substring(0, description.indexOf('_'));

            if (!IMMUTABLE_PRE_POLICY_NAMES.contains(migration.filename())) {
                assertThat(action)
                        .as("%s must begin with an approved action verb", migration.filename())
                        .isIn(ACTION_VERBS);
            }
            assertThat(description)
                    .as("%s must identify more than a generic change", migration.filename())
                    .isNotIn(GENERIC_DESCRIPTIONS)
                    .doesNotEndWith("_changes")
                    .doesNotEndWith("_migration")
                    .doesNotEndWith("_schema");
        }
    }

    @Test
    void migrationPolicyDocumentsSequentialDescriptiveNames() throws IOException {
        assertThat(Files.readString(POLICY, StandardCharsets.UTF_8))
                .contains("M-010")
                .contains("Sequential and descriptive migration names")
                .contains("Versions start at `V1`, increase by one")
                .contains("Descriptions use lowercase `snake_case`")
                .contains("begin with an action verb")
                .contains("Never fill an old gap");
    }

    private static List<MigrationName> migrationNames() throws IOException {
        try (var files = Files.list(MIGRATIONS)) {
            return files.filter(Files::isRegularFile)
                    .map(path -> parse(path.getFileName().toString()))
                    .toList();
        }
    }

    private static MigrationName parse(String filename) {
        Matcher matcher = NAME.matcher(filename);
        assertThat(matcher.matches())
                .as("Migration must match V<number>__descriptive_snake_case.sql: %s", filename)
                .isTrue();
        return new MigrationName(Integer.parseInt(matcher.group(1)), matcher.group(2), filename);
    }

    private record MigrationName(int version, String description, String filename) {}
}
