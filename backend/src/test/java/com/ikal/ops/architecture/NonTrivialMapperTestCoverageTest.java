package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class NonTrivialMapperTestCoverageTest {
    private static final Path MAIN = Path.of("src", "main", "java", "com", "ikal", "ops");
    private static final Path TEST = Path.of("src", "test", "java", "com", "ikal", "ops");

    @Test
    void everyNonTrivialMapperHasFocusedUnitCoverage() throws Exception {
        List<String> missing = new ArrayList<>();
        try (var sources = Files.walk(MAIN)) {
            for (Path mapper : sources
                    .filter(path -> path.toString().contains("mapper"))
                    .filter(path -> path.getFileName().toString().endsWith("Mapper.java"))
                    .toList()) {
                String mapperName = mapper.getFileName().toString().replace(".java", "");
                if (hasTest(mapperName)) {
                    continue;
                }
                String source = Files.readString(mapper, StandardCharsets.UTF_8);
                if (source.contains("interface " + mapperName)
                        && testedImplementationExists(mapper.getParent(), mapperName)) {
                    continue;
                }
                missing.add(MAIN.relativize(mapper) + " requires focused mapper tests");
            }
        }

        assertThat(missing).as("non-trivial mappings require explicit projection tests").isEmpty();
    }

    private static boolean testedImplementationExists(Path mapperDirectory, String contract)
            throws Exception {
        try (var implementations = Files.list(mapperDirectory)) {
            for (Path implementation : implementations
                    .filter(path -> path.toString().endsWith(".java"))
                    .toList()) {
                String source = Files.readString(implementation, StandardCharsets.UTF_8);
                String implementationName = implementation.getFileName().toString()
                        .replace(".java", "");
                if (source.contains("implements " + contract) && hasTest(implementationName)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean hasTest(String typeName) throws Exception {
        try (var tests = Files.walk(TEST)) {
            return tests.anyMatch(path -> path.getFileName().toString()
                    .equals(typeName + "Test.java"));
        }
    }
}
