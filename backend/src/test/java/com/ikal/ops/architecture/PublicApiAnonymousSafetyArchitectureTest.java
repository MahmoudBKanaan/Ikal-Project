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
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Guards the SKB anonymous/public API trust boundary. */
@Tag("unit")
class PublicApiAnonymousSafetyArchitectureTest {

    private static final Path MAIN_JAVA = Path.of("src", "main", "java");
    private static final Path SECURITY_CONFIG = MAIN_JAVA.resolve(Path.of(
            "com", "ikal", "ops", "security", "SecurityConfig.java"));
    private static final Set<String> EXPLICIT_ANONYMOUS_WRITES = Set.of(
            "/api/v1/public/contact-messages",
            "/api/v1/public/job-applications",
            "/api/v1/public/job-applications/cv/upload-request",
            "/api/v1/public/job-applications/cv/upload-request/*/complete");

    @Test
    void publicGetApisAndOnlyReviewedPublicWritesAreAnonymous() throws IOException {
        String security = Files.readString(SECURITY_CONFIG, StandardCharsets.UTF_8);

        assertThat(security)
                .contains("antMatcher(HttpMethod.GET, \"/api/v1/public/**\")")
                .doesNotContain("antMatcher(HttpMethod.POST, \"/api/v1/public/**\")");
        for (String path : EXPLICIT_ANONYMOUS_WRITES) {
            assertThat(security)
                    .as("reviewed anonymous write must be explicitly permit-listed: %s", path)
                    .contains("\"" + path + "\"");
        }
    }

    @Test
    void publicControllersMustRemainAnonymousThinServiceBoundaries() throws IOException {
        List<String> violations = new ArrayList<>();
        for (Path controller : publicControllerFiles()) {
            String source = Files.readString(controller, StandardCharsets.UTF_8);
            List<String> forbidden = List.of(
                    "CurrentUser", "@PreAuthorize", "Authentication", "Principal",
                    "SecurityContext", ".repository.", "JpaRepository", "EntityManager");
            for (String token : forbidden) {
                if (source.contains(token)) {
                    violations.add(relative(controller) + " contains " + token);
                }
            }
        }

        assertThat(violations)
                .as("Anonymous controllers must not depend on identity or persistence: %s", violations)
                .isEmpty();
    }

    @Test
    void anonymousRequestDtosCannotAcceptServerOwnedSecurityState() throws IOException {
        List<String> violations = new ArrayList<>();
        for (Path file : javaFiles()) {
            String name = file.getFileName().toString();
            if (!name.startsWith("Public") || !name.endsWith("Request.java")) {
                continue;
            }
            String source = withoutComments(Files.readString(file, StandardCharsets.UTF_8));
            for (String forbiddenField : List.of(
                    "ikalCompanyId", "legalEntityId", "status", "createdAt", "updatedAt",
                    "createdBy", "updatedBy", "deletedAt", "deletedBy", "version",
                    "paid", "paymentStatus", "role", "permissions")) {
                if (source.matches("(?s).*\\b" + forbiddenField + "\\b\\s*[,)].*")) {
                    violations.add(relative(file) + " accepts " + forbiddenField);
                }
            }
        }

        assertThat(violations)
                .as("Public requests must not accept server-owned state: %s", violations)
                .isEmpty();
    }

    @Test
    void publicResponsesMustNotDeclareSecretOrInternalTenantFields() throws IOException {
        List<String> violations = new ArrayList<>();
        for (Path file : javaFiles()) {
            String name = file.getFileName().toString();
            if (!name.contains("Public") || !name.endsWith("Response.java")) {
                continue;
            }
            String source = withoutComments(Files.readString(file, StandardCharsets.UTF_8))
                    .toLowerCase(Locale.ROOT);
            for (String forbidden : List.of(
                    "ikalcompanyid", "secretref", "credential",
                    "password", "cvstoragekey", "rawpayload", "deletedat", "deletedby")) {
                if (source.contains(forbidden)) {
                    violations.add(relative(file) + " contains " + forbidden);
                }
            }
        }

        assertThat(violations)
                .as("Public responses must not expose tenant internals or secrets: %s", violations)
                .isEmpty();
    }

    private static List<Path> publicControllerFiles() throws IOException {
        List<Path> controllers = new ArrayList<>();
        for (Path file : javaFiles()) {
            String source = Files.readString(file, StandardCharsets.UTF_8);
            if (source.contains("@RestController") && source.contains("/api/v1/public")) {
                controllers.add(file);
            }
        }
        assertThat(controllers).as("public controllers must be discoverable").isNotEmpty();
        return controllers;
    }

    private static List<Path> javaFiles() throws IOException {
        try (Stream<Path> paths = Files.walk(MAIN_JAVA)) {
            return paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".java"))
                    .toList();
        }
    }

    private static String relative(Path file) {
        return MAIN_JAVA.relativize(file).toString().replace('\\', '/');
    }

    private static String withoutComments(String source) {
        return source.replaceAll("(?s)/\\*.*?\\*/", " ")
                .replaceAll("(?m)//.*$", " ");
    }
}
