package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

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
                "coupon",
                "crm",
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
                "payroll",
                "platformorder",
                "product",
                "purchasing",
                "security",
                "social",
                "vat",
                "wallet",
                "waste",
                "zatca");
        Set<String> moduleSubpackages = Set.of("api", "domain", "dto", "event", "mapper", "repository", "service");
        Set<String> commonSubpackages = Set.of("api", "audit", "config", "context", "domain", "exception", "i18n", "validation");

        assertThat(root).isDirectory();
        assertThat(root.resolve("common")).isDirectory();
        assertThat(commonSubpackages).allSatisfy(subpackage ->
                assertThat(root.resolve("common").resolve(subpackage)).isDirectory());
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
