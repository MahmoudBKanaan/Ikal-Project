package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class SeedBrandsNotHardCodedControllerRoutesTest {

    private static final Path MAIN_JAVA = Path.of("src/main/java");
    private static final Pattern MAPPING = Pattern.compile(
            "(?s)@(?:Request|Get|Post|Put|Patch|Delete)Mapping\\s*\\((.*?)\\)");
    private static final List<Pattern> FORBIDDEN_ROUTE_SEGMENTS = List.of(
            routeIdentity("sh(?:%E2%80%99|%27|['’_-])?hala"),
            routeIdentity("shabab"),
            routeIdentity("cheesy[_-]?pal"),
            routeIdentity("luqma"));

    @Test
    void springControllerMappingsNeverEncodeSeedBrandIdentities() throws IOException {
        for (Path source : javaSources()) {
            String content = Files.readString(source, StandardCharsets.UTF_8);
            Matcher mappings = MAPPING.matcher(content);
            while (mappings.find()) {
                String annotationArguments = mappings.group(1);
                for (Pattern brandRoute : FORBIDDEN_ROUTE_SEGMENTS) {
                    assertThat(brandRoute.matcher(annotationArguments).find())
                            .as("Controller routes must resolve brands from data, not hard-code %s in %s",
                                    brandRoute, source)
                            .isFalse();
                }
            }
        }
    }

    @Test
    void documentedGenericBrandRoutePatternsRemainAllowed() {
        for (String route : List.of(
                "/api/v1/brands/{brandId}",
                "/api/v1/public/brands/{brandCode}",
                "/api/v1/public/brands/{brandCode}/menu")) {
            for (Pattern brandIdentity : FORBIDDEN_ROUTE_SEGMENTS) {
                assertThat(brandIdentity.matcher(route).find()).isFalse();
            }
        }
    }

    private static Pattern routeIdentity(String identity) {
        return Pattern.compile("(?iu)(?:^|[/\\\"'])" + identity + "(?:$|[/\\\"'?&#])");
    }

    private static List<Path> javaSources() throws IOException {
        try (Stream<Path> files = Files.walk(MAIN_JAVA)) {
            return files.filter(path -> path.getFileName().toString().endsWith(".java"))
                    .toList();
        }
    }
}
