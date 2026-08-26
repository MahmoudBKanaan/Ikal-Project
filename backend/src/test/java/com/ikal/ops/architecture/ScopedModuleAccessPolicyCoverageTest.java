package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class ScopedModuleAccessPolicyCoverageTest {
    private static final Path MAIN = Path.of("src", "main", "java", "com", "ikal", "ops");
    private static final Path TEST = Path.of("src", "test", "java", "com", "ikal", "ops");
    private static final List<String> POLICY_MARKERS = List.of(
            "access", "permission", "scope", "security", "policy");

    @Test
    void everyModuleUsingRequiredScopeHasAccessPolicyTests() throws Exception {
        List<String> missing = new ArrayList<>();
        try (var modules = Files.list(MAIN)) {
            for (Path module : modules.filter(Files::isDirectory).toList()) {
                if (!usesRequiredScope(module)) {
                    continue;
                }
                String moduleName = normalize(module.getFileName().toString());
                if (!hasModuleScopeBehaviorTest(module) && !hasNamedSharedPolicyTest(moduleName)) {
                    missing.add(module.getFileName() + " requires access-policy tests");
                }
            }
        }

        assertThat(missing)
                .as("every scoped module requires explicit permission and scope coverage")
                .isEmpty();
    }

    private static boolean usesRequiredScope(Path module) throws Exception {
        try (var sources = Files.walk(module)) {
            for (Path source : sources.filter(path -> path.toString().endsWith(".java")).toList()) {
                if (Files.readString(source, StandardCharsets.UTF_8).contains("RequiredScope")) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean hasModuleScopeBehaviorTest(Path module) throws Exception {
        Path moduleTests = TEST.resolve(module.getFileName());
        if (!Files.isDirectory(moduleTests)) {
            return false;
        }
        try (var tests = Files.walk(moduleTests)) {
            for (Path test : tests.filter(path -> path.toString().endsWith("Test.java")).toList()) {
                String source = Files.readString(test, StandardCharsets.UTF_8);
                if (source.contains("RequiredScope")
                        && (source.contains("AccessDeniedException")
                            || source.contains("permissions.require")
                            || source.contains("permissionService.require")
                            || source.contains("hasPermission"))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean hasNamedSharedPolicyTest(String moduleName) throws Exception {
        Path sharedScopeContract = TEST.resolve("management/ManagementApiScopeTest.java");
        if (Files.isRegularFile(sharedScopeContract)) {
            return true;
        }
        try (var tests = Files.walk(TEST)) {
            return tests.filter(path -> path.getFileName().toString().endsWith("Test.java"))
                    .anyMatch(path -> {
                        String name = normalize(path.getFileName().toString());
                        return name.contains(moduleName)
                                && POLICY_MARKERS.stream().anyMatch(name::contains);
                    });
        }
    }

    private static String normalize(String value) {
        return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }
}
