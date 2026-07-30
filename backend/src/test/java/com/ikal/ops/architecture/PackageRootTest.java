package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Package root and base tree checks for SKB v3 layout ({@code com.ikal.ops}).
 * Full SKB package-layout enforcement is in {@link SkbV3PackageLayoutArchitectureTest}.
 */
@Tag("unit")
class PackageRootTest {

    private static final String PACKAGE_ROOT = "com.ikal.ops";

    @Test
    void mainJavaSourcesUseIkalOpsPackageRoot() throws IOException {
        List<Path> javaFiles = javaFilesUnder(Path.of("src/main/java"));

        assertThat(javaFiles).isNotEmpty();
        assertThat(javaFiles)
                .allSatisfy(javaFile -> assertThat(packageDeclaration(javaFile))
                        .startsWith("package " + PACKAGE_ROOT));
    }

    @Test
    void testJavaSourcesUseIkalOpsPackageRoot() throws IOException {
        List<Path> javaFiles = javaFilesUnder(Path.of("src/test/java"));

        assertThat(javaFiles).isNotEmpty();
        assertThat(javaFiles)
                .allSatisfy(javaFile -> assertThat(packageDeclaration(javaFile))
                        .startsWith("package " + PACKAGE_ROOT));
    }

    @Test
    void mainPackageTreeContainsKnowledgeBaseBaseStructure() {
        Path root = Path.of("src/main/java/com/ikal/ops");
        Set<String> modules = Set.of(
                "accounting",
                "analytics",
                "attendance",
                "audit",
                "bottleneck",
                "brand",
                "cashier",
                "complaint",
                "content",
                "coupon",
                "crm",
                "customer",
                "delivery",
                "devproject",
                "file",
                "hr",
                "integration",
                "inventory",
                "kitchen",
                "legalentity",
                "loyalty",
                "marketing",
                "menu",
                "notification",
                "order",
                "organization",
                "outlet",
                "payment",
                "payroll",
                "platformorder",
                "product",
                "purchasing",
                "recruitment",
                "security",
                "social",
                "vat",
                "wallet",
                "waste",
                "zatca");
        Set<String> moduleSubpackages = Set.of("api", "domain", "dto", "event", "mapper", "repository", "service");
        Set<String> commonSubpackages = Set.of(
                "api",
                "audit",
                "config",
                "context",
                "domain",
                "dto",
                "event",
                "exception",
                "i18n",
                "mapper",
                "repository",
                "service",
                "validation");

        assertThat(root).isDirectory();
        assertThat(root.resolve("common")).isDirectory();
        assertThat(commonSubpackages).allSatisfy(subpackage ->
                assertThat(root.resolve("common").resolve(subpackage)).isDirectory());
        // SKB §6.3–§6.4 foundation packages that must be kept (common already asserted above).
        assertThat(root.resolve("config")).isDirectory();
        assertThat(root.resolve("security")).isDirectory();
        assertThat(root.resolve("audit")).isDirectory();
        assertThat(modules).allSatisfy(module -> {
            Path moduleRoot = root.resolve(module);
            assertThat(moduleRoot).isDirectory();
            assertThat(moduleSubpackages).allSatisfy(subpackage ->
                    assertThat(moduleRoot.resolve(subpackage)).isDirectory());
        });
    }

    private static List<Path> javaFilesUnder(Path sourceRoot) throws IOException {
        try (Stream<Path> paths = Files.walk(sourceRoot)) {
            return paths
                    .filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".java"))
                    .toList();
        }
    }

    private static String packageDeclaration(Path javaFile) throws IOException {
        return Files.lines(javaFile)
                .filter(line -> line.startsWith("package "))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing package declaration: " + javaFile));
    }
}
