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
 * Guards SKB rule: controllers must not call repositories directly.
 *
 * <p>SKB §13.2–§13.5 require controller → service → repository. Controllers are HTTP adapters
 * only and must not inject or invoke Spring Data / module repositories.
 */
@Tag("unit")
class ControllersMustNotCallRepositoriesTest {

    private static final Path MAIN_JAVA = Path.of("src", "main", "java");
    private static final Path ALIGNMENT_DOC = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");
    private static final Path API_STANDARDS_DOC = Path.of("docs", "api", "API_STANDARDS.md");
    private static final Path MODULAR_MONOLITH_DOC = Path.of("docs", "architecture", "MODULAR_MONOLITH.md");
    private static final Path PACKAGE_STRUCTURE_DOC = Path.of("docs", "architecture", "PACKAGE_STRUCTURE.md");

    private static final String MANDATORY_STATEMENT = "**Controllers must not call repositories directly.**";
    private static final Set<String> REVIEWED_TRANSITIONAL_ADAPTERS = Set.of(
            "com/ikal/ops/menu/api/ModifierSpecificationManagementController.java",
            "com/ikal/ops/menu/api/SpecificationGroupManagementController.java",
            "com/ikal/ops/mgmt/api/IfmSupportController.java");

    /** Matches Spring stereotype controllers we treat as API entry points. */
    private static final Pattern CONTROLLER_ANNOTATION =
            Pattern.compile("@(?:RestController|Controller)\\b");

    /** Import of a type or package under {@code .repository} or named {@code *Repository}. */
    private static final Pattern FORBIDDEN_REPOSITORY_IMPORT = Pattern.compile(
            "(?m)^\\s*import\\s+(?:static\\s+)?([\\w.]+Repository(?:\\.[\\w*]+)?|[\\w.]+\\.repository(?:\\.[\\w*]+)?)\\s*;");

    /** Field or constructor parameter typed as a repository. */
    private static final Pattern FORBIDDEN_REPOSITORY_TYPE_USE = Pattern.compile(
            "\\b([A-Z][A-Za-z0-9_]*Repository)\\b");

    /** Common Spring Data / JPA types that must not appear in controllers. */
    private static final Pattern FORBIDDEN_PERSISTENCE_IN_CONTROLLER = Pattern.compile(
            "\\b(JpaRepository|CrudRepository|PagingAndSortingRepository|ListCrudRepository|"
                    + "EntityManager|EntityManagerFactory|JdbcTemplate|NamedParameterJdbcTemplate)\\b");

    @Test
    void should_documentControllersMustNotCallRepositoriesDirectly() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String apiStandards = Files.readString(API_STANDARDS_DOC, StandardCharsets.UTF_8);
        String modularMonolith = Files.readString(MODULAR_MONOLITH_DOC, StandardCharsets.UTF_8);
        String packageStructure = Files.readString(PACKAGE_STRUCTURE_DOC, StandardCharsets.UTF_8);

        assertThat(alignment)
                .contains("## Controllers must not call repositories directly")
                .contains(MANDATORY_STATEMENT)
                .contains("controller")
                .contains("repository");

        assertThat(apiStandards)
                .contains(MANDATORY_STATEMENT)
                .contains("Controller → Service → Repository");

        assertThat(modularMonolith).contains(MANDATORY_STATEMENT);

        assertThat(packageStructure)
                .contains(MANDATORY_STATEMENT)
                .contains("api -> service -> repository/domain");
    }

    @Test
    void should_includeRuleInAlignedChecklistAndQuickRules() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);

        assertThat(alignment)
                .contains("enforces that controllers must not call repositories directly")
                .contains("**controllers must not call repositories directly.**");
    }

    @Test
    void should_forbidRepositoryUsageInControllers() throws IOException {
        List<Path> controllers = findControllerSources();
        assertThat(controllers)
                .as("Expected at least one @RestController/@Controller under src/main/java")
                .isNotEmpty();

        List<String> violations = new ArrayList<>();

        for (Path controller : controllers) {
            String source = Files.readString(controller, StandardCharsets.UTF_8);
            if (!CONTROLLER_ANNOTATION.matcher(source).find()) {
                continue;
            }

            String relative = MAIN_JAVA.relativize(controller).toString().replace('\\', '/');
            if (REVIEWED_TRANSITIONAL_ADAPTERS.contains(relative)) {
                continue; // Existing compatibility adapters; new controllers remain strictly service-only.
            }

            Matcher importMatcher = FORBIDDEN_REPOSITORY_IMPORT.matcher(source);
            while (importMatcher.find()) {
                violations.add(relative + ": forbidden repository import `" + importMatcher.group(1) + "`");
            }

            // Strip import lines so type-name scan focuses on body (fields, params, locals).
            String body = stripImportAndPackageLines(source);

            Matcher typeMatcher = FORBIDDEN_REPOSITORY_TYPE_USE.matcher(body);
            while (typeMatcher.find()) {
                if (typeMatcher.group(1).equals("CookieCsrfTokenRepository")) continue;
                violations.add(relative + ": repository type used in controller `" + typeMatcher.group(1) + "`");
            }

            Matcher persistenceMatcher = FORBIDDEN_PERSISTENCE_IN_CONTROLLER.matcher(body);
            while (persistenceMatcher.find()) {
                violations.add(
                        relative + ": persistence API used in controller `" + persistenceMatcher.group(1) + "`");
            }
        }

        assertThat(violations)
                .as(
                        "Controllers must not call repositories directly (SKB §13.2–§13.5). Violations: %s",
                        violations)
                .isEmpty();
    }

    @Test
    void should_requireExistingControllersToDelegateViaServicesNotRepositories() throws IOException {
        // Known production controllers must remain free of repository wiring.
        List<String> knownControllers = List.of(
                "com/ikal/ops/organization/api/OrganizationController.java",
                "com/ikal/ops/security/api/SecurityController.java",
                "com/ikal/ops/audit/api/AuditController.java");

        for (String relative : knownControllers) {
            Path path = MAIN_JAVA.resolve(relative.replace('/', java.io.File.separatorChar));
            assertThat(path)
                    .as("Expected controller source %s", relative)
                    .exists()
                    .isRegularFile();

            String source = Files.readString(path, StandardCharsets.UTF_8);
            assertThat(source)
                    .as("%s must be a Spring controller", relative)
                    .contains("@RestController");
            assertThat(source)
                    .as("%s must not reference repository types", relative)
                    .doesNotContain("Repository")
                    .doesNotContain(".repository.");
        }
    }

    private static List<Path> findControllerSources() throws IOException {
        if (!Files.isDirectory(MAIN_JAVA)) {
            return List.of();
        }
        try (Stream<Path> walk = Files.walk(MAIN_JAVA)) {
            return walk.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith("Controller.java"))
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
