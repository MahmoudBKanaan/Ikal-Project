package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Guards SKB v3: portfolio brands are database records, never service-level constants or branches. */
@Tag("unit")
class SeedBrandsNotHardCodedServicesTest {

    private static final Path MAIN_JAVA = Path.of("src", "main", "java");
    private static final List<String> FORBIDDEN_PORTFOLIO_TOKENS = List.of(
            "shhala",
            "shabab",
            "cheesypal",
            "luqma",
            "lastapas",
            "papel",
            "tillit");

    @Test
    void productionServicesMustNotHardCodeCurrentOrObsoleteBrands() throws IOException {
        List<Path> serviceFiles;
        try (Stream<Path> paths = Files.walk(MAIN_JAVA)) {
            serviceFiles = paths
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".java"))
                    .filter(SeedBrandsNotHardCodedServicesTest::isServiceSource)
                    .sorted()
                    .toList();
        }

        assertThat(serviceFiles).as("production service sources must be discoverable").isNotEmpty();
        for (Path serviceFile : serviceFiles) {
            String normalized = normalize(Files.readString(serviceFile, StandardCharsets.UTF_8));
            for (String portfolioToken : FORBIDDEN_PORTFOLIO_TOKENS) {
                assertThat(normalized)
                        .as(
                                "Service %s must resolve Brand records from data and must not hard-code '%s'",
                                serviceFile,
                                portfolioToken)
                        .doesNotContain(portfolioToken);
            }
        }
    }

    private static boolean isServiceSource(Path path) {
        String portablePath = path.toString().replace('\\', '/').toLowerCase(Locale.ROOT);
        String fileName = path.getFileName().toString();
        return portablePath.contains("/service/") || fileName.endsWith("Service.java");
    }

    private static String normalize(String source) {
        return source.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }
}
