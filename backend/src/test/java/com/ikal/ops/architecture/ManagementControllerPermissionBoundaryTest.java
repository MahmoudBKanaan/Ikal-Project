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
    private static final Pattern AUTHORITY = Pattern.compile(
            "@PreAuthorize\\(\"hasAuthority\\('[a-z0-9._-]+'\\)\"\\)");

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
                int permissionChecks = occurrences(AUTHORITY, source);

                assertThat(routes).as(controller + " routes").isPositive();
                assertThat(permissionChecks)
                        .as(controller + " explicit authority checks")
                        .isEqualTo(routes);
                assertThat(source).doesNotContain("@PreAuthorize(\"isAuthenticated()\")");
            }
        }
        assertThat(controllerCount).as("management controllers discovered").isPositive();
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
