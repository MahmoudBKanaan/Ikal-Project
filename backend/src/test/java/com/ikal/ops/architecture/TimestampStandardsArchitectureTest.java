package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class TimestampStandardsArchitectureTest {

    private static final Path MAIN_JAVA_DIR = Path.of("src/main/java");
    private static final Path MIGRATION_DIR = Path.of("src/main/resources/db/migration");

    @Test
    void mainCodeDoesNotUseLocalDateTimeForTechnicalTimestamps() throws IOException {
        List<Path> javaFiles;
        try (Stream<Path> files = Files.walk(MAIN_JAVA_DIR)) {
            javaFiles = files.filter(path -> path.toString().endsWith(".java"))
                    .filter(path -> !path.toString().replace('\\', '/').contains("/common/time/"))
                    .toList();
        }

        assertThat(javaFiles).isNotEmpty();

        for (Path javaFile : javaFiles) {
            String source = Files.readString(javaFile);

            assertThat(source)
                    .as("Use Instant for persisted technical timestamps instead of LocalDateTime: %s", javaFile)
                    .doesNotContain("LocalDateTime");
        }
    }

    @Test
    void migrationsUseTimestamptzForTechnicalTimestamps() throws IOException {
        List<Path> migrations;
        try (Stream<Path> files = Files.list(MIGRATION_DIR)) {
            migrations = files.filter(path -> path.getFileName().toString().endsWith(".sql")).toList();
        }

        assertThat(migrations).isNotEmpty();

        for (Path migration : migrations) {
            String sql = Files.readString(migration);
            String normalized = sql.toUpperCase();

            assertThat(normalized)
                    .as("Use TIMESTAMPTZ instead of plain TIMESTAMP in migration: %s", migration.getFileName())
                    .doesNotContain(" TIMESTAMP ")
                    .doesNotContain(" TIMESTAMP,")
                    .doesNotContain(" TIMESTAMP)");
        }
    }
}
