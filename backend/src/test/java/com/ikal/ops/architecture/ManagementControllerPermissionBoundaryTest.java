package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class ManagementControllerPermissionBoundaryTest {
    private static final Pattern ROUTE = Pattern.compile(
            "@(Get|Post|Patch|Put|Delete)Mapping(?:\\(|\\s)");
    private static final Pattern AUTHORIZATION = Pattern.compile("@PreAuthorize\\(");
    private static final Pattern AUTHORITY_EXPRESSION = Pattern.compile(
            "@PreAuthorize\\(\"has(?:Authority|AnyAuthority|AllAuthorities)\\(");

    @Test
    void everyManagementControllerRouteDeclaresExplicitPermission() throws Exception {
        Path sourceRoot = Path.of("src", "main", "java", "com", "ikal", "ops");
        int controllerCount = 0;
        try (Stream<Path> paths = Files.walk(sourceRoot)) {
            for (Path controller : paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString()
                            .endsWith("ManagementController.java"))
                    .toList()) {
                controllerCount++;
                String source = Files.readString(controller);
                int routes = occurrences(ROUTE, source);
                int permissionChecks = occurrences(AUTHORIZATION, source);
                boolean classLevelPermission = source.indexOf("@PreAuthorize") >= 0
                        && source.indexOf("@PreAuthorize") < source.indexOf("public class");

                assertThat(routes).as(controller + " routes").isPositive();
                assertThat(classLevelPermission || permissionChecks == routes)
                        .as(controller + " explicit method or class authority boundary")
                        .isTrue();
                assertThat(source).doesNotContain("@PreAuthorize(\"isAuthenticated()\")");
            }
        }
        assertThat(controllerCount).as("management controllers discovered").isPositive();
    }

    @Test
    void everyProtectedControllerOperationUsesStableAuthoritySyntaxAndApiEnvelope() throws Exception {
        Path sourceRoot = Path.of("src", "main", "java", "com", "ikal", "ops");
        int protectedOperations = 0;
        try (Stream<Path> paths = Files.walk(sourceRoot)) {
            for (Path controller : paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith("Controller.java"))
                    .toList()) {
                String source = Files.readString(controller);
                int authorizations = occurrences(AUTHORIZATION, source);
                if (authorizations == 0) continue;
                int stableAuthorizations = occurrences(AUTHORITY_EXPRESSION, source);
                boolean constantAuthorityExpression = source.contains("@PreAuthorize(ACCESS)");
                // Customer/applicant/employee self-service controllers use isAuthenticated().
                if (stableAuthorizations == 0 && !constantAuthorityExpression) continue;
                int routes = occurrences(ROUTE, source);
                protectedOperations += routes;
                if (!constantAuthorityExpression) {
                    assertThat(stableAuthorizations)
                            .as(controller + " stable permission expressions")
                            .isEqualTo(authorizations);
                }
                int envelopes = occurrences(Pattern.compile("public\\s+ApiResponse\\s*<"), source);
                int binaryDownloads = occurrences(
                        Pattern.compile("public\\s+ResponseEntity<byte\\[\\]>") , source);
                assertThat(envelopes + binaryDownloads)
                        .as(controller + " response envelopes")
                        .isGreaterThanOrEqualTo(routes);
            }
        }
        assertThat(protectedOperations).as("protected management operations discovered")
                .isGreaterThan(400);
    }

    private static int occurrences(Pattern pattern, String source) {
        int count = 0;
        var matcher = pattern.matcher(source);
        while (matcher.find()) {
            count++;
        }
        return count;
    }
}
