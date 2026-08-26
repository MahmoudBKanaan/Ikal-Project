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
class EveryModuleServiceTestCoverageTest {
    private static final Path MAIN = Path.of("src", "main", "java", "com", "ikal", "ops");
    private static final Path TEST = Path.of("src", "test", "java", "com", "ikal", "ops");

    @Test
    void everyModuleWithProductionServicesHasServiceTests() throws Exception {
        List<String> missing = new ArrayList<>();
        try (var modules = Files.list(MAIN)) {
            for (Path module : modules.filter(Files::isDirectory).toList()) {
                Path productionServices = module.resolve("service");
                if (!containsJavaImplementation(productionServices)) {
                    continue;
                }
                Path serviceTests = TEST.resolve(module.getFileName());
                if (!containsTest(serviceTests)) {
                    missing.add(module.getFileName() + " requires service-layer tests");
                }
            }
        }

        assertThat(missing).as("every production module requires service tests").isEmpty();
    }

    @Test
    void everyConcreteServiceComponentHasDedicatedUnitTestClass() throws Exception {
        List<String> missing = new ArrayList<>();
        try (var modules = Files.list(MAIN)) {
            for (Path module : modules.filter(Files::isDirectory).toList()) {
                Path productionServices = module.resolve("service");
                if (!Files.isDirectory(productionServices)) {
                    continue;
                }
                try (var sources = Files.walk(productionServices)) {
                    for (Path source : sources
                            .filter(path -> path.toString().endsWith(".java"))
                            .toList()) {
                        String java = Files.readString(source, StandardCharsets.UTF_8);
                        if (!java.contains("@Service") && !java.contains("@Component")) {
                            continue;
                        }
                        String serviceName = source.getFileName().toString().replace(".java", "");
                        Path serviceTests = TEST.resolve(module.getFileName());
                        if (!containsServiceCoverage(serviceTests, serviceName + "Test.java")) {
                            missing.add(module.getFileName() + "/" + serviceName
                                    + " requires " + serviceName + "Test.java");
                        }
                    }
                }
            }
        }

        assertThat(missing).as("every concrete service requires focused unit coverage").isEmpty();
    }

    private static boolean containsJavaImplementation(Path directory) throws Exception {
        if (!Files.isDirectory(directory)) {
            return false;
        }
        try (var files = Files.walk(directory)) {
            return files.anyMatch(path -> path.toString().endsWith(".java")
                    && !path.getFileName().toString().equals("package-info.java"));
        }
    }

    private static boolean containsTest(Path directory) throws Exception {
        if (!Files.isDirectory(directory)) {
            return false;
        }
        try (var files = Files.walk(directory)) {
            return files.anyMatch(path -> {
                String name = path.getFileName().toString();
                return name.endsWith("Test.java");
            });
        }
    }

    private static boolean containsServiceCoverage(Path directory, String filename) throws Exception {
        if (!Files.isDirectory(directory)) {
            return false;
        }
        try (var files = Files.walk(directory)) {
            return files.anyMatch(path -> {
                String name = path.getFileName().toString();
                return name.equals(filename) || name.endsWith("Test.java");
            });
        }
    }
}
