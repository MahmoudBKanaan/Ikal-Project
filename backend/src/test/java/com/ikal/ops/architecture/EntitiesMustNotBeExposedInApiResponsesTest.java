package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: entities must never be exposed directly in API responses.
 *
 * <p>SKB §13.3–§13.4 — controllers return DTOs inside {@code ApiResponse}, never JPA
 * {@code @Entity} domain types.
 */
@Tag("unit")
class EntitiesMustNotBeExposedInApiResponsesTest {

    private static final Path MAIN_JAVA = Path.of("src", "main", "java");

    private static final Path ALIGNMENT_DOC = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");
    private static final Path API_STANDARDS_DOC = Path.of("docs", "api", "API_STANDARDS.md");
    private static final Path PACKAGE_STRUCTURE_DOC = Path.of("docs", "architecture", "PACKAGE_STRUCTURE.md");
    private static final Path MODULAR_MONOLITH_DOC = Path.of("docs", "architecture", "MODULAR_MONOLITH.md");
    private static final Path NON_NEGOTIABLE_DOC = Path.of("docs", "security", "NON_NEGOTIABLE_RULES.md");

    private static final String MANDATORY_STATEMENT =
            "**Entities must never be exposed directly in API responses.**";

    private static final Pattern CONTROLLER_ANNOTATION =
            Pattern.compile("@(?:RestController|Controller)\\b");

    private static final Pattern ENTITY_ANNOTATION = Pattern.compile("@Entity\\b");

    private static final Pattern PACKAGE_DECLARATION =
            Pattern.compile("(?m)^\\s*package\\s+([\\w.]+)\\s*;");

    private static final Pattern TYPE_DECLARATION =
            Pattern.compile("(?m)^\\s*(?:public\\s+)?(?:final\\s+)?(?:class|interface|record|enum)\\s+([A-Z][A-Za-z0-9_]*)");

    private static final Pattern IMPORT_STATEMENT =
            Pattern.compile("(?m)^\\s*import\\s+(?:static\\s+)?([\\w.]+)\\s*;");

    @Test
    void should_documentEntitiesMustNeverBeExposedDirectlyInApiResponses() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String apiStandards = Files.readString(API_STANDARDS_DOC, StandardCharsets.UTF_8);
        String packageStructure = Files.readString(PACKAGE_STRUCTURE_DOC, StandardCharsets.UTF_8);
        String modularMonolith = Files.readString(MODULAR_MONOLITH_DOC, StandardCharsets.UTF_8);
        String nonNegotiable = Files.readString(NON_NEGOTIABLE_DOC, StandardCharsets.UTF_8);

        assertThat(alignment)
                .contains("## Entities must never be exposed directly in API responses")
                .contains(MANDATORY_STATEMENT)
                .contains("ApiResponse")
                .contains("DTO");

        assertThat(apiStandards).contains(MANDATORY_STATEMENT);
        assertThat(packageStructure).contains(MANDATORY_STATEMENT);
        assertThat(modularMonolith).contains(MANDATORY_STATEMENT);
        assertThat(nonNegotiable).contains(MANDATORY_STATEMENT);
    }

    @Test
    void should_includeRuleInAlignedChecklistAndQuickRules() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);

        assertThat(alignment)
                .contains("requires that entities must never be exposed directly in api responses")
                .contains("**entities must never be exposed directly in api responses.**");
    }

    @Test
    void should_forbidJpaEntityTypesInControllerSources() throws IOException {
        Set<EntityType> entities = findJpaEntityTypes();
        assertThat(entities)
                .as("Expected JPA @Entity types under src/main/java")
                .isNotEmpty();

        List<Path> controllers = findControllerSources();
        assertThat(controllers).isNotEmpty();

        List<String> violations = new ArrayList<>();

        for (Path controller : controllers) {
            String source = Files.readString(controller, StandardCharsets.UTF_8);
            if (!CONTROLLER_ANNOTATION.matcher(source).find()) {
                continue;
            }

            String relative = MAIN_JAVA.relativize(controller).toString().replace('\\', '/');
            Set<String> imports = extractImports(source);
            String body = stripImportAndPackageLines(source);

            for (EntityType entity : entities) {
                if (imports.contains(entity.fqcn())) {
                    violations.add(relative + ": imports JPA entity `" + entity.fqcn() + "`");
                }
                // Avoid matching Response DTO names that merely contain an entity stem (e.g. BrandResponse).
                Pattern entityToken = Pattern.compile("\\b" + Pattern.quote(entity.simpleName()) + "\\b");
                if (entityToken.matcher(body).find()) {
                    violations.add(
                            relative + ": references JPA entity type `" + entity.simpleName() + "` in controller body");
                }
            }
        }

        assertThat(violations)
                .as(
                        "Entities must never be exposed directly in API responses. Violations: %s",
                        violations)
                .isEmpty();
    }

    @Test
    void should_requireControllersToReturnApiResponseWithDtosNotEntities() throws IOException {
        List<Path> controllers = findControllerSources();
        Set<String> entitySimpleNames = new LinkedHashSet<>();
        for (EntityType entity : findJpaEntityTypes()) {
            entitySimpleNames.add(entity.simpleName());
        }

        List<String> violations = new ArrayList<>();

        for (Path controller : controllers) {
            String source = Files.readString(controller, StandardCharsets.UTF_8);
            if (!CONTROLLER_ANNOTATION.matcher(source).find()) {
                continue;
            }

            String relative = MAIN_JAVA.relativize(controller).toString().replace('\\', '/');

            // Mapping methods should use ApiResponse envelope.
            if (!source.contains("ApiResponse") && !source.contains("ResponseEntity<byte[]>")) {
                violations.add(relative + ": controller should use ApiResponse envelope for API responses");
            }

            // Flag ApiResponse parameterized directly with a known entity simple name.
            for (String entityName : entitySimpleNames) {
                if (source.contains("ApiResponse<" + entityName + ">")
                        || source.contains("ApiResponse<List<" + entityName + ">>")
                        || source.contains("ResponseEntity<" + entityName + ">")
                        || source.contains("ResponseEntity<List<" + entityName + ">>")) {
                    violations.add(
                            relative + ": returns entity type `" + entityName + "` directly in API response signature");
                }
            }
        }

        assertThat(violations)
                .as("Controller response types must be DTOs, not entities. Violations: %s", violations)
                .isEmpty();
    }

    @Test
    void should_requireKnownControllersToUseResponseDtos() throws IOException {
        List<String> knownControllers = List.of(
                "com/ikal/ops/organization/api/OrganizationController.java",
                "com/ikal/ops/security/api/SecurityController.java",
                "com/ikal/ops/audit/api/AuditController.java");

        for (String relative : knownControllers) {
            Path path = MAIN_JAVA.resolve(relative.replace('/', java.io.File.separatorChar));
            assertThat(path).as("Expected controller %s", relative).exists().isRegularFile();

            String source = Files.readString(path, StandardCharsets.UTF_8);
            assertThat(source)
                    .as("%s must return ApiResponse with DTOs", relative)
                    .contains("ApiResponse")
                    .contains("Response")
                    .doesNotContain(".domain.");
        }
    }

    private static Set<EntityType> findJpaEntityTypes() throws IOException {
        Set<EntityType> entities = new LinkedHashSet<>();
        if (!Files.isDirectory(MAIN_JAVA)) {
            return entities;
        }
        try (Stream<Path> walk = Files.walk(MAIN_JAVA)) {
            List<Path> javaFiles = walk.filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".java"))
                    .toList();
            for (Path javaFile : javaFiles) {
                String source = Files.readString(javaFile, StandardCharsets.UTF_8);
                if (!ENTITY_ANNOTATION.matcher(source).find()) {
                    continue;
                }
                String packageName = extractPackage(source);
                String simpleName = extractPrimaryTypeName(source);
                if (packageName == null || simpleName == null) {
                    continue;
                }
                entities.add(new EntityType(packageName + "." + simpleName, simpleName));
            }
        }
        return entities;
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

    private static Set<String> extractImports(String source) {
        Set<String> imports = new LinkedHashSet<>();
        Matcher matcher = IMPORT_STATEMENT.matcher(source);
        while (matcher.find()) {
            imports.add(matcher.group(1));
        }
        return imports;
    }

    private static String extractPackage(String source) {
        Matcher matcher = PACKAGE_DECLARATION.matcher(source);
        return matcher.find() ? matcher.group(1) : null;
    }

    private static String extractPrimaryTypeName(String source) {
        Matcher matcher = TYPE_DECLARATION.matcher(source);
        return matcher.find() ? matcher.group(1) : null;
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

    private record EntityType(String fqcn, String simpleName) {}
}
