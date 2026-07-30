package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.OpenApiConfig;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class PublicOpenApiControllerCoverageTest {
    private static final Pattern BASE_PATH = Pattern.compile(
            "@RequestMapping\\(\\\"([^\\\"]+)\\\"\\)");

    @Test
    void everyPublicControllerIsIncludedInPublicOpenApiPathGroup() throws Exception {
        Path sourceRoot = Path.of("src", "main", "java", "com", "ikal", "ops");
        List<String> publicControllerPaths = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(sourceRoot)) {
            for (Path controller : paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().startsWith("Public"))
                    .filter(path -> path.getFileName().toString().endsWith("Controller.java"))
                    .toList()) {
                Matcher matcher = BASE_PATH.matcher(Files.readString(controller));
                assertThat(matcher.find()).as(controller.toString()).isTrue();
                publicControllerPaths.add(matcher.group(1));
            }
        }

        assertThat(publicControllerPaths).isNotEmpty()
                .allSatisfy(path -> assertThat(path).startsWith(OpenApiConfig.API_BASE_PATH + "/public"));
        assertThat(OpenApiConfig.PUBLIC_API_PATH).isEqualTo("/api/v1/public/**");
    }
}
