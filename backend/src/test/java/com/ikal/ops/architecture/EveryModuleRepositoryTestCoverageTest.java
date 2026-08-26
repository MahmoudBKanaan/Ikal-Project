package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class EveryModuleRepositoryTestCoverageTest {
    private static final Path MAIN = Path.of("src", "main", "java", "com", "ikal", "ops");
    private static final Path TEST = Path.of("src", "test", "java", "com", "ikal", "ops");

    @Test
    void everyModuleWithRepositoriesHasRepositoryTests() throws Exception {
        List<String> missing = new ArrayList<>();
        try (var modules = Files.list(MAIN)) {
            for (Path module : modules.filter(Files::isDirectory).toList()) {
                Path repositories = module.resolve("repository");
                if (!containsProductionRepository(repositories)) {
                    continue;
                }
                Path repositoryTests = TEST.resolve(module.getFileName());
                if (!containsRepositoryTest(repositoryTests)) {
                    missing.add(module.getFileName() + " requires repository-layer tests");
                }
            }
        }

        assertThat(missing).as("every persistence module requires repository tests").isEmpty();
    }

    private static boolean containsProductionRepository(Path directory) throws Exception {
        if (!Files.isDirectory(directory)) {
            return false;
        }
        try (var files = Files.walk(directory)) {
            return files.anyMatch(path -> path.toString().endsWith(".java")
                    && !path.getFileName().toString().equals("package-info.java"));
        }
    }

    private static boolean containsRepositoryTest(Path directory) throws Exception {
        if (!Files.isDirectory(directory)) {
            return false;
        }
        try (var files = Files.walk(directory)) {
            return files.anyMatch(path -> {
                String name = path.getFileName().toString();
                return name.endsWith("Test.java") || name.endsWith("IT.java");
            });
        }
    }
}
