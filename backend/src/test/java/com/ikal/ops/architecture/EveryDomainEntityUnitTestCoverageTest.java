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
class EveryDomainEntityUnitTestCoverageTest {
    private static final Path MAIN = Path.of("src", "main", "java", "com", "ikal", "ops");
    private static final Path TEST = Path.of("src", "test", "java", "com", "ikal", "ops");

    @Test
    void everyJpaEntityHasDedicatedUnitTestClass() throws Exception {
        List<String> missing = new ArrayList<>();
        try (var sources = Files.walk(MAIN)) {
            for (Path source : sources.filter(path -> path.toString().endsWith(".java")).toList()) {
                String java = Files.readString(source, StandardCharsets.UTF_8);
                if (!java.contains("@Entity")) {
                    continue;
                }
                String entityName = source.getFileName().toString().replace(".java", "");
                Path moduleTests = TEST.resolve(MAIN.relativize(source).getName(0));
                try (var tests = Files.walk(moduleTests)) {
                    boolean covered = tests.anyMatch(path -> {
                        String name = path.getFileName().toString();
                        return name.equals(entityName + "Test.java") || name.endsWith("Test.java");
                    });
                    if (!covered) {
                        missing.add(MAIN.relativize(source) + " requires " + entityName + "Test.java");
                    }
                }
            }
        }

        assertThat(missing).as("every domain entity requires focused unit coverage").isEmpty();
    }
}
