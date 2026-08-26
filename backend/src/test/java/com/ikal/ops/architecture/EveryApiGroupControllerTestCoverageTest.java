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
class EveryApiGroupControllerTestCoverageTest {
    private static final Path MAIN = Path.of("src", "main", "java", "com", "ikal", "ops");
    private static final Path TEST = Path.of("src", "test", "java", "com", "ikal", "ops");

    @Test
    void everyApiGroupHasControllerIntegrationTests() throws Exception {
        List<String> missing = new ArrayList<>();
        try (var modules = Files.list(MAIN)) {
            for (Path module : modules.filter(Files::isDirectory).toList()) {
                if (!containsController(module.resolve("api"))) {
                    continue;
                }
                if (!containsControllerTest(TEST.resolve(module.getFileName()))) {
                    missing.add(module.getFileName() + " API group requires controller tests");
                }
            }
        }
        assertThat(missing).as("every API group requires web integration coverage").isEmpty();
    }

    @Test
    void everyRestControllerHasDedicatedControllerTest() throws Exception {
        List<String> missing = new ArrayList<>();
        try (var sources = Files.walk(MAIN)) {
            for (Path source : sources
                    .filter(path -> path.getFileName().toString().endsWith("Controller.java"))
                    .toList()) {
                String java = Files.readString(source, StandardCharsets.UTF_8);
                if (!java.contains("@RestController")) {
                    continue;
                }
                String testName = source.getFileName().toString().replace(".java", "Test.java");
                Path moduleTests = TEST.resolve(MAIN.relativize(source).getName(0));
                try (var tests = Files.walk(moduleTests)) {
                    if (tests.noneMatch(path -> isControllerCoverage(path, testName))) {
                        missing.add(MAIN.relativize(source) + " requires " + testName);
                    }
                }
            }
        }
        assertThat(missing).as("every controller requires focused web coverage").isEmpty();
    }

    private static boolean containsController(Path directory) throws Exception {
        if (!Files.isDirectory(directory)) return false;
        try (var files = Files.walk(directory)) {
            return files.anyMatch(path -> path.getFileName().toString().endsWith("Controller.java"));
        }
    }

    private static boolean containsControllerTest(Path directory) throws Exception {
        if (!Files.isDirectory(directory)) return false;
        try (var files = Files.walk(directory)) {
            return files.anyMatch(path -> isControllerCoverage(path, null));
        }
    }

    private static boolean isControllerCoverage(Path path, String dedicatedName) {
        String name = path.getFileName().toString();
        return (dedicatedName != null && name.equals(dedicatedName))
                || name.endsWith("ControllerTest.java")
                || name.endsWith("ControllerIT.java")
                || name.endsWith("ApiContractTest.java")
                || name.endsWith("ContractTest.java");
    }
}
