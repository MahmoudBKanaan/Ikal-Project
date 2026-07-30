package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class EnumStorageStrategyArchitectureTest {

    private static final Path MAIN_JAVA_DIR = Path.of("src/main/java");
    private static final Path MIGRATION_DIR = Path.of("src/main/resources/db/migration");
    private static final Pattern ENUM_LIKE_NUMERIC_COLUMN = Pattern.compile(
            "\\b(status|[a-z0-9_]+_(status|type|method|severity|provider_code|scope_type))\\s+"
                    + "(SMALLINT|INTEGER|INT|BIGINT)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern ENUM_CONSTANT = Pattern.compile("[A-Z][A-Z0-9_]*");

    @Test
    void mainCodeDoesNotUseOrdinalEnumPersistence() throws IOException {
        List<Path> javaFiles;
        try (Stream<Path> files = Files.walk(MAIN_JAVA_DIR)) {
            javaFiles = files.filter(path -> path.toString().endsWith(".java")).toList();
        }

        assertThat(javaFiles).isNotEmpty();

        for (Path javaFile : javaFiles) {
            String source = Files.readString(javaFile);

            assertThat(source)
                    .as("JPA enums must use EnumType.STRING, never ordinal storage: %s", javaFile)
                    .doesNotContain("EnumType.ORDINAL");

            if (source.contains("@Enumerated")) {
                assertThat(source)
                        .as("@Enumerated mappings must declare EnumType.STRING explicitly: %s", javaFile)
                        .contains("EnumType.STRING");
            }
        }
    }

    @Test
    void enumConstantsUseUppercaseSnakeCase() throws Exception {
        List<Path> enumFiles;
        try (Stream<Path> files = Files.walk(MAIN_JAVA_DIR)) {
            enumFiles = files.filter(path -> path.toString().endsWith(".java"))
                    .filter(path -> {
                        try {
                            String source = Files.readString(path)
                                    .replaceAll("(?s)/\\*.*?\\*/", "")
                                    .replaceAll("(?m)//.*$", "");
                            return source.matches("(?s).*\\benum\\s+\\w+\\s*\\{.*");
                        } catch (IOException exception) {
                            throw new IllegalStateException(exception);
                        }
                    })
                    .toList();
        }

        for (Path enumFile : enumFiles) {
            String source = Files.readString(enumFile)
                    .replaceAll("(?s)/\\*.*?\\*/", "")
                    .replaceAll("(?m)//.*$", "");
            var declarations = Pattern.compile("\\benum\\s+(\\w+)\\s*\\{").matcher(source);
            String outerClass = MAIN_JAVA_DIR.relativize(enumFile).toString()
                    .replace('\\', '.')
                    .replace('/', '.')
                    .replaceFirst("\\.java$", "");
            String outerSimpleName = enumFile.getFileName().toString().replaceFirst("\\.java$", "");

            while (declarations.find()) {
                String enumName = declarations.group(1);
                String enumClassName = enumName.equals(outerSimpleName)
                        ? outerClass
                        : outerClass + "$" + enumName;
                Class<?> enumClass = Class.forName(enumClassName);
                assertThat(enumClass.isEnum()).as(enumClassName).isTrue();
                for (Object constant : enumClass.getEnumConstants()) {
                    assertThat(((Enum<?>) constant).name())
                            .as("Enum constants must use uppercase snake case: %s", enumFile)
                            .matches(ENUM_CONSTANT);
                }
            }
        }
    }

    @Test
    void migrationsStoreEnumLikeColumnsAsTextNotNumbers() throws IOException {
        List<Path> migrations;
        try (Stream<Path> files = Files.list(MIGRATION_DIR)) {
            migrations = files.filter(path -> path.getFileName().toString().endsWith(".sql")).toList();
        }

        assertThat(migrations).isNotEmpty();

        for (Path migration : migrations) {
            String sql = Files.readString(migration);

            assertThat(sql)
                    .as("Enum-like status/type columns must be text, not numeric ordinals: %s",
                            migration.getFileName())
                    .doesNotContainPattern(ENUM_LIKE_NUMERIC_COLUMN);
        }
    }
}
