package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class MinimumDevelopmentSeedDataTest {

    private static final Path MIGRATIONS = Path.of("src/main/resources/db/migration");
    private static final Path STRATEGY = Path.of("docs/database/SEED_DATA_STRATEGY.md");
    private static final Pattern INSERT_TARGET = Pattern.compile("(?i)\\bINSERT\\s+INTO\\s+([a-z][a-z0-9_]*)");
    private static final Set<String> MINIMUM_BOOTSTRAP_TABLES =
            Set.of("ikal_companies", "permissions", "roles", "role_permissions", "brands",
                    "access_scopes", "sales_channels", "notification_templates", "menus",
                    "menu_categories", "menu_items", "seed_public_menu_categories",
                    "seed_public_menu_items");

    @Test
    void sharedSeedMigrationsWriteOnlyMinimumBootstrapTables() throws IOException {
        try (Stream<Path> files = Files.list(MIGRATIONS)) {
            for (Path seed : files.filter(path -> path.getFileName().toString().contains("__seed_")).toList()) {
                Matcher inserts = INSERT_TARGET.matcher(executableSql(seed));
                while (inserts.find()) {
                    assertThat(inserts.group(1).toLowerCase(Locale.ROOT))
                            .as("%s must remain minimum bootstrap data", seed.getFileName())
                            .isIn(MINIMUM_BOOTSTRAP_TABLES);
                }
            }
        }
    }

    @Test
    void sharedFlywayHistoryContainsNoEnvironmentSpecificFakeDataMigration() throws IOException {
        try (Stream<Path> files = Files.list(MIGRATIONS)) {
            assertThat(files.map(path -> path.getFileName().toString().toLowerCase(Locale.ROOT)))
                    .noneMatch(name -> name.contains("__seed_dev_")
                            || name.contains("__seed_local_")
                            || name.contains("__seed_demo_")
                            || name.contains("__seed_sample_")
                            || name.contains("__seed_fake_"));
        }
    }

    @Test
    void strategyDocumentsTheMinimumLocalDevBoundary() throws IOException {
        assertThat(Files.readString(STRATEGY, StandardCharsets.UTF_8).replaceAll("\\s+", " "))
                .contains("minimum local/dev bootstrap")
                .contains("must not create sample users")
                .contains("Add fake scenario data only through explicit local/dev test fixtures");
    }

    private static String executableSql(Path migration) throws IOException {
        String sql = Files.readString(migration, StandardCharsets.UTF_8);
        sql = sql.replaceAll("(?s)/\\*.*?\\*/", " ");
        return sql.replaceAll("(?m)--.*$", " ");
    }
}
