package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class NamingConventionsArchitectureTest {

    private static final Path MAIN_JAVA_DIR = Path.of("src/main/java");
    private static final Path TEST_JAVA_DIR = Path.of("src/test/java");
    private static final Path TEST_SUPPORT_JAVA_DIR = TEST_JAVA_DIR.resolve("com/ikal/ops/support");
    private static final Path MIGRATION_DIR = Path.of("src/main/resources/db/migration");
    private static final Pattern JAVA_TYPE_NAME = Pattern.compile("[A-Z][A-Za-z0-9]*\\.java");
    private static final Pattern TEST_TYPE_NAME = Pattern.compile("[A-Z][A-Za-z0-9]*(Test|IT|IntegrationTest)\\.java");
    private static final Pattern MIGRATION_NAME = Pattern.compile("V\\d+__[a-z0-9]+(_[a-z0-9]+)*\\.sql");
    private static final Pattern MIGRATION_VERSION = Pattern.compile("^V(\\d+)__");
    private static final Pattern SNAKE_CASE_IDENTIFIER = Pattern.compile("[a-z][a-z0-9_]*");

    @Test
    void mainJavaTypesUsePascalCaseFileNames() throws IOException {
        List<Path> javaFiles = javaFilesUnder(MAIN_JAVA_DIR);

        assertThat(javaFiles).isNotEmpty();
        for (Path javaFile : javaFiles) {
            if (javaFile.getFileName().toString().equals("package-info.java")) {
                continue;
            }
            assertThat(javaFile.getFileName().toString())
                    .as("Main Java type file names must use PascalCase: %s", javaFile)
                    .matches(JAVA_TYPE_NAME);
        }
    }

    @Test
    void testJavaTypesUsePascalCaseAndTestSuffixes() throws IOException {
        List<Path> javaFiles = javaFilesUnder(TEST_JAVA_DIR);

        assertThat(javaFiles).isNotEmpty();
        for (Path javaFile : javaFiles) {
            if (javaFile.startsWith(TEST_SUPPORT_JAVA_DIR)) {
                assertThat(javaFile.getFileName().toString())
                        .as("Test support Java type file names must use PascalCase: %s", javaFile)
                        .matches(JAVA_TYPE_NAME);
                continue;
            }
            assertThat(javaFile.getFileName().toString())
                    .as("Test Java type file names must use PascalCase and test suffixes: %s", javaFile)
                    .matches(TEST_TYPE_NAME);
        }
    }

    @Test
    void javaPackagesStayUnderIkalOpsRoot() throws IOException {
        List<Path> javaFiles = new ArrayList<>(javaFilesUnder(MAIN_JAVA_DIR));
        javaFiles.addAll(javaFilesUnder(TEST_JAVA_DIR));

        for (Path javaFile : javaFiles) {
            String source = Files.readString(javaFile);

            assertThat(source)
                    .as("Java packages must stay under com.ikal.ops: %s", javaFile)
                    .contains("package com.ikal.ops");
        }
    }

    @Test
    void flywayMigrationsUseVersionedSnakeCaseNames() throws IOException {
        List<Path> migrations;
        try (Stream<Path> files = Files.list(MIGRATION_DIR)) {
            migrations = files.filter(path -> path.getFileName().toString().endsWith(".sql")).toList();
        }

        assertThat(migrations).isNotEmpty();
        for (Path migration : migrations) {
            assertThat(migration.getFileName().toString())
                    .as("Flyway migration names must use V<version>__lowercase_snake_case.sql: %s", migration)
                    .matches(MIGRATION_NAME);
        }
    }

    @Test
    void flywayMigrationVersionsAreUnique() throws IOException {
        Map<String, List<String>> migrationsByVersion;
        try (Stream<Path> files = Files.list(MIGRATION_DIR)) {
            migrationsByVersion = files
                    .map(path -> path.getFileName().toString())
                    .filter(name -> name.endsWith(".sql"))
                    .collect(Collectors.groupingBy(name -> {
                        var matcher = MIGRATION_VERSION.matcher(name);
                        return matcher.find() ? matcher.group(1) : name;
                    }));
        }

        Map<String, List<String>> duplicates = migrationsByVersion.entrySet().stream()
                .filter(entry -> entry.getValue().size() > 1)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

        assertThat(duplicates)
                .as("Flyway migration versions must be unique")
                .isEmpty();
    }

    @Test
    void migrationSqlUsesLowercaseSnakeCaseObjectNames() throws IOException {
        List<Path> migrations;
        try (Stream<Path> files = Files.list(MIGRATION_DIR)) {
            migrations = files.filter(path -> path.getFileName().toString().endsWith(".sql")).toList();
        }

        for (Path migration : migrations) {
            String sql = Files.readString(migration)
                    .replaceAll("(?s)/\\*.*?\\*/", " ")
                    .replaceAll("(?m)--.*$", " ");

            assertSnakeCaseObjectNames(migration, sql,
                    "CREATE TABLE\\s+(?:IF\\s+NOT\\s+EXISTS\\s+)?([a-zA-Z0-9_]+)");
            assertSnakeCaseObjectNames(migration, sql,
                    "ALTER TABLE\\s+(?:IF\\s+EXISTS\\s+)?([a-zA-Z0-9_]+)");
            assertSnakeCaseObjectNames(migration, sql,
                    "CREATE INDEX\\s+(?:IF\\s+NOT\\s+EXISTS\\s+)?([a-zA-Z0-9_]+)");
            assertSnakeCaseObjectNames(migration, sql, "ADD CONSTRAINT\\s+([a-zA-Z0-9_]+)");
        }
    }

    private static List<Path> javaFilesUnder(Path directory) throws IOException {
        try (Stream<Path> files = Files.walk(directory)) {
            return files.filter(path -> path.toString().endsWith(".java")).toList();
        }
    }

    private static void assertSnakeCaseObjectNames(Path migration, String sql, String expression) {
        var matcher = Pattern.compile(expression).matcher(sql);
        while (matcher.find()) {
            assertThat(matcher.group(1))
                    .as("SQL object names must use lowercase snake_case in %s", migration.getFileName())
                    .matches(SNAKE_CASE_IDENTIFIER);
        }
    }
}
