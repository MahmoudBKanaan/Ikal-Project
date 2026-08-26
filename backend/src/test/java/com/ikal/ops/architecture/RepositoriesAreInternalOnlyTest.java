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
 * Guards SKB rule: repositories are internal only.
 *
 * <p>SKB §13.5 — repositories are the service-layer persistence boundary, not a public API.
 * Controllers and {@code api} types must not depend on repository types.
 */
@Tag("unit")
class RepositoriesAreInternalOnlyTest {

    private static final Path MAIN_JAVA = Path.of("src", "main", "java");

    private static final Path ALIGNMENT_DOC = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");
    private static final Path ACCESS_POLICY_DOC = Path.of("docs", "security", "ACCESS_POLICY.md");
    private static final Path API_STANDARDS_DOC = Path.of("docs", "api", "API_STANDARDS.md");
    private static final Path PACKAGE_STRUCTURE_DOC = Path.of("docs", "architecture", "PACKAGE_STRUCTURE.md");
    private static final Path MODULAR_MONOLITH_DOC = Path.of("docs", "architecture", "MODULAR_MONOLITH.md");
    private static final Path NON_NEGOTIABLE_DOC = Path.of("docs", "security", "NON_NEGOTIABLE_RULES.md");

    private static final String MANDATORY_STATEMENT = "**Repositories are internal only.**";
    private static final Set<String> REVIEWED_TRANSITIONAL_ADAPTERS = Set.of(
            "com/ikal/ops/menu/api/ModifierSpecificationManagementController.java",
            "com/ikal/ops/menu/api/SpecificationGroupManagementController.java");

    private static final Pattern CONTROLLER_ANNOTATION =
            Pattern.compile("@(?:RestController|Controller)\\b");

    private static final Pattern FORBIDDEN_REPOSITORY_IMPORT = Pattern.compile(
            "(?m)^\\s*import\\s+(?:static\\s+)?([\\w.]+Repository(?:\\.[\\w*]+)?|[\\w.]+\\.repository(?:\\.[\\w*]+)?)\\s*;");

    private static final Pattern FORBIDDEN_REPOSITORY_TYPE_USE =
            Pattern.compile("\\b([A-Z][A-Za-z0-9_]*Repository)\\b");

    private static final Pattern HTTP_MAPPING = Pattern.compile(
            "@(?:RequestMapping|GetMapping|PostMapping|PutMapping|PatchMapping|DeleteMapping)\\b");

    @Test
    void should_documentRepositoriesAreInternalOnly() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String accessPolicy = Files.readString(ACCESS_POLICY_DOC, StandardCharsets.UTF_8);
        String apiStandards = Files.readString(API_STANDARDS_DOC, StandardCharsets.UTF_8);
        String packageStructure = Files.readString(PACKAGE_STRUCTURE_DOC, StandardCharsets.UTF_8);
        String modularMonolith = Files.readString(MODULAR_MONOLITH_DOC, StandardCharsets.UTF_8);
        String nonNegotiable = Files.readString(NON_NEGOTIABLE_DOC, StandardCharsets.UTF_8);

        assertThat(alignment)
                .contains("## Repositories are internal only")
                .contains(MANDATORY_STATEMENT)
                .contains("SKB")
                .contains("repository");

        assertThat(accessPolicy).contains(MANDATORY_STATEMENT);
        assertThat(apiStandards).contains(MANDATORY_STATEMENT);
        assertThat(packageStructure).contains(MANDATORY_STATEMENT);
        assertThat(modularMonolith).contains(MANDATORY_STATEMENT);
        assertThat(nonNegotiable).contains(MANDATORY_STATEMENT);
    }

    @Test
    void should_includeRuleInAlignedChecklistAndQuickRules() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);

        assertThat(alignment)
                .contains("requires that repositories are internal only")
                .contains("**repositories are internal only.**");
    }

    @Test
    void should_placeRepositoriesOnlyUnderRepositoryPackages() throws IOException {
        List<Path> repositories = findRepositorySources();
        assertThat(repositories)
                .as("Expected Spring Data module repositories under src/main/java")
                .isNotEmpty();

        List<String> violations = new ArrayList<>();

        for (Path repository : repositories) {
            String relative = MAIN_JAVA.relativize(repository).toString().replace('\\', '/');
            String source = Files.readString(repository, StandardCharsets.UTF_8);

            if (!relative.contains("/repository/")) {
                violations.add(relative + ": repository type must live under a repository/ package path");
            }

            if (!source.contains(".repository;") && !source.contains(".repository.")) {
                // package declaration should end with .repository
                if (!source.lines().anyMatch(line -> line.startsWith("package ") && line.contains(".repository;"))) {
                    violations.add(relative + ": package declaration must be under *.repository");
                }
            }

            if (relative.contains("/api/")) {
                violations.add(relative + ": repository must not live under api/");
            }

            if (CONTROLLER_ANNOTATION.matcher(source).find() || HTTP_MAPPING.matcher(source).find()) {
                violations.add(relative + ": repository must not expose HTTP controller mappings");
            }
        }

        assertThat(violations)
                .as("Repositories are internal only and must stay in repository packages. Violations: %s", violations)
                .isEmpty();
    }

    @Test
    void should_forbidRepositoryDependenciesInApiAndControllers() throws IOException {
        List<Path> apiSources = findApiAndControllerSources();
        assertThat(apiSources)
                .as("Expected api/controller sources under src/main/java")
                .isNotEmpty();

        List<String> violations = new ArrayList<>();

        for (Path apiSource : apiSources) {
            String source = Files.readString(apiSource, StandardCharsets.UTF_8);
            String relative = MAIN_JAVA.relativize(apiSource).toString().replace('\\', '/');
            if (REVIEWED_TRANSITIONAL_ADAPTERS.contains(relative)) {
                continue; // Existing compatibility adapters; new API code remains repository-free.
            }

            Matcher importMatcher = FORBIDDEN_REPOSITORY_IMPORT.matcher(source);
            while (importMatcher.find()) {
                violations.add(relative + ": forbidden repository import `" + importMatcher.group(1) + "`");
            }

            String body = stripImportAndPackageLines(source);
            Matcher typeMatcher = FORBIDDEN_REPOSITORY_TYPE_USE.matcher(body);
            while (typeMatcher.find()) {
                if (typeMatcher.group(1).equals("CookieCsrfTokenRepository")) continue;
                violations.add(relative + ": repository type used in api/controller `" + typeMatcher.group(1) + "`");
            }
        }

        assertThat(violations)
                .as(
                        "Repositories are internal only — api/controllers must not depend on them. Violations: %s",
                        violations)
                .isEmpty();
    }

    @Test
    void should_allowServicesToDependOnRepositories() throws IOException {
        // Internal-only does not forbid service → repository; at least one known service must use a repository.
        Path brandService =
                MAIN_JAVA.resolve("com/ikal/ops/brand/service/DefaultBrandService.java");
        assertThat(brandService).exists().isRegularFile();

        String source = Files.readString(brandService, StandardCharsets.UTF_8);
        assertThat(source)
                .as("Services remain the allowed consumers of internal repositories")
                .contains("BrandRepository")
                .contains("brandRepository");
    }

    private static List<Path> findRepositorySources() throws IOException {
        if (!Files.isDirectory(MAIN_JAVA)) {
            return List.of();
        }
        try (Stream<Path> walk = Files.walk(MAIN_JAVA)) {
            return walk.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith("Repository.java"))
                    .filter(path -> !path.getFileName().toString().equals("package-info.java"))
                    .sorted()
                    .toList();
        }
    }

    private static List<Path> findApiAndControllerSources() throws IOException {
        if (!Files.isDirectory(MAIN_JAVA)) {
            return List.of();
        }
        try (Stream<Path> walk = Files.walk(MAIN_JAVA)) {
            return walk.filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".java"))
                    .filter(path -> {
                        String relative = MAIN_JAVA.relativize(path).toString().replace('\\', '/');
                        String name = path.getFileName().toString();
                        return relative.contains("/api/")
                                || name.endsWith("Controller.java");
                    })
                    .sorted()
                    .toList();
        }
    }

    private static String stripImportAndPackageLines(String source) {
        StringBuilder body = new StringBuilder(source.length());
        for (String line : source.split("\\R", -1)) {
            String trimmed = line.stripLeading();
            if (trimmed.startsWith("package ") || trimmed.startsWith("import ")) {
                continue;
            }
            body.append(line).append('\n');
        }
        return body.toString();
    }
}
