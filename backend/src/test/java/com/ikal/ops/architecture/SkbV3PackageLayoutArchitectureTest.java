package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Architecture tests that enforce the SKB v3 package layout (SKB §6.2–§6.5).
 *
 * <p>Complements focused tests (active MVP subpackages, optional subpackages, package-info,
 * foundation keep, organization split) with an end-to-end layout guard.
 */
@Tag("unit")
class SkbV3PackageLayoutArchitectureTest {

    private static final Path MODULE_ROOT = Path.of("src", "main", "java", "com", "ikal", "ops");
    private static final Path MAIN_JAVA = Path.of("src", "main", "java");
    private static final Path TEST_JAVA = Path.of("src", "test", "java");
    private static final Path ALIGNMENT_DOC = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");
    private static final Path PACKAGE_STRUCTURE_DOC = Path.of("docs", "architecture", "PACKAGE_STRUCTURE.md");
    private static final Path SKB_V3 = Path.of("Server knowledge base V3.txt");

    private static final String PACKAGE_ROOT = "com.ikal.ops";

    /** SKB §6.3 top-level package structure (required module folders). */
    private static final Set<String> SKB_PACKAGE_STRUCTURE_MODULES = Set.of(
            "common",
            "config",
            "security",
            "audit",
            "organization",
            "legalentity",
            "brand",
            "outlet",
            "kitchen",
            "product",
            "menu",
            "order",
            "platformorder",
            "payment",
            "delivery",
            "customer",
            "crm",
            "loyalty",
            "wallet",
            "coupon",
            "complaint",
            "content",
            "recruitment",
            "hr",
            "notification",
            "file",
            "integration",
            "analytics",
            "inventory",
            "purchasing",
            "waste",
            "accounting",
            "vat",
            "zatca",
            "payroll",
            "devproject");

    /** SKB §6.4 active MVP modules (package names). */
    private static final Set<String> ACTIVE_MVP_MODULES = Set.of(
            "common",
            "config",
            "security",
            "audit",
            "organization",
            "legalentity",
            "brand",
            "outlet",
            "kitchen",
            "product",
            "menu",
            "order",
            "payment",
            "customer",
            "complaint",
            "content",
            "recruitment",
            "hr",
            "notification",
            "file",
            "integration",
            "payroll",
            "inventory",
            "purchasing",
            "waste",
            "accounting");

    /** SKB §6.4 post-MVP modules (package names present as placeholders). */
    private static final Set<String> POST_MVP_MODULES = Set.of(
            "loyalty",
            "wallet",
            "coupon",
            "crm",
            "delivery",
            "analytics",
            "vat",
            "zatca");

    /** SKB §6.5 required standard subpackages for business modules. */
    private static final List<String> STANDARD_SUBPACKAGES =
            List.of("domain", "repository", "service", "api", "dto", "mapper", "event");

    /** SKB §6.5 optional subpackage names. */
    private static final Set<String> OPTIONAL_SUBPACKAGES =
            Set.of("command", "query", "policy", "validation", "integration");

    /** Known non-standard but allowed folders under specific modules. */
    private static final Set<String> ALLOWED_EXTRA_COMMON_SUBPACKAGES =
            Set.of("context", "exception", "i18n", "config", "audit");

    @Test
    void should_useLowercaseComIkalOpsPackageRootOnly() throws IOException {
        assertThat(MODULE_ROOT).isDirectory();

        List<Path> mainJava = javaFilesUnder(MAIN_JAVA);
        List<Path> testJava = javaFilesUnder(TEST_JAVA);
        assertThat(mainJava).isNotEmpty();
        assertThat(testJava).isNotEmpty();

        for (Path javaFile : mainJava) {
            String declaration = packageDeclaration(javaFile);
            assertThat(declaration)
                    .as("Main source %s must use package root %s", javaFile, PACKAGE_ROOT)
                    .startsWith("package " + PACKAGE_ROOT);
            assertThat(declaration.toLowerCase(Locale.ROOT))
                    .as("Must not use mixed-case com.Ikal.ops root: %s", javaFile)
                    .doesNotContain("package com.ikal.ops".replace("ikal", "Ikal"));
            assertThat(declaration)
                    .as("Must not use com.Ikal.ops: %s", javaFile)
                    .doesNotStartWith("package com.Ikal.ops");
        }

        for (Path javaFile : testJava) {
            assertThat(packageDeclaration(javaFile))
                    .as("Test source %s must use package root %s", javaFile, PACKAGE_ROOT)
                    .startsWith("package " + PACKAGE_ROOT);
        }
    }

    @Test
    void should_containAllSkbPackageStructureModules() {
        for (String module : SKB_PACKAGE_STRUCTURE_MODULES) {
            assertThat(MODULE_ROOT.resolve(module))
                    .as("SKB §6.3 package structure requires module '%s'", module)
                    .isDirectory();
        }
    }

    @Test
    void should_keepFoundationPackagesCommonConfigSecurityAudit() {
        for (String foundation : List.of("common", "config", "security", "audit")) {
            assertThat(MODULE_ROOT.resolve(foundation))
                    .as("Foundation package '%s' must be kept (SKB §6.4)", foundation)
                    .isDirectory();
            assertThat(MODULE_ROOT.resolve(foundation).resolve("package-info.java"))
                    .as("Foundation package '%s' must be documented", foundation)
                    .exists()
                    .isRegularFile();
        }
    }

    @Test
    void should_giveActiveMvpModulesStandardSubpackageLayout() {
        for (String module : ACTIVE_MVP_MODULES) {
            Path modulePath = MODULE_ROOT.resolve(module);
            assertThat(modulePath)
                    .as("Active MVP module '%s' must exist", module)
                    .isDirectory();
            for (String sub : STANDARD_SUBPACKAGES) {
                assertThat(modulePath.resolve(sub))
                        .as("Active MVP module '%s' must have standard subpackage '%s' (SKB §6.5)", module, sub)
                        .isDirectory();
            }
        }
    }

    @Test
    void should_givePostMvpPlaceholderModulesStandardSubpackageLayoutWhenPresent() {
        for (String module : POST_MVP_MODULES) {
            Path modulePath = MODULE_ROOT.resolve(module);
            assertThat(modulePath)
                    .as("Post-MVP placeholder module '%s' must exist as package shell", module)
                    .isDirectory();
            for (String sub : STANDARD_SUBPACKAGES) {
                assertThat(modulePath.resolve(sub))
                        .as("Post-MVP module '%s' should keep standard subpackage '%s' for layout consistency", module, sub)
                        .isDirectory();
            }
        }
    }

    @Test
    void should_splitOrganizationFamilyIntoSkbModules() {
        assertThat(MODULE_ROOT.resolve("organization")).isDirectory();
        assertThat(MODULE_ROOT.resolve("legalentity")).isDirectory();
        assertThat(MODULE_ROOT.resolve("brand")).isDirectory();
        assertThat(MODULE_ROOT.resolve("outlet")).isDirectory();
        assertThat(MODULE_ROOT.resolve("kitchen")).isDirectory();

        assertThat(MODULE_ROOT.resolve("organization").resolve("domain").resolve("Brand.java")).doesNotExist();
        assertThat(MODULE_ROOT.resolve("organization").resolve("domain").resolve("LegalEntity.java")).doesNotExist();
        assertThat(MODULE_ROOT.resolve("organization").resolve("domain").resolve("Outlet.java")).doesNotExist();
        assertThat(MODULE_ROOT.resolve("organization").resolve("domain").resolve("Kitchen.java")).doesNotExist();

        assertThat(MODULE_ROOT.resolve("brand").resolve("domain").resolve("Brand.java")).exists();
        assertThat(MODULE_ROOT.resolve("legalentity").resolve("domain").resolve("LegalEntity.java")).exists();
        assertThat(MODULE_ROOT.resolve("outlet").resolve("domain").resolve("Outlet.java")).exists();
        assertThat(MODULE_ROOT.resolve("kitchen").resolve("domain").resolve("Kitchen.java")).exists();
        assertThat(MODULE_ROOT.resolve("kitchen").resolve("domain").resolve("BrandKitchen.java")).exists();
    }

    @Test
    void should_ensureEachTopLevelModuleHasPackageInfo() throws IOException {
        for (String module : listTopLevelModules()) {
            Path packageInfo = MODULE_ROOT.resolve(module).resolve("package-info.java");
            assertThat(packageInfo)
                    .as("Module '%s' must have package-info documentation", module)
                    .exists()
                    .isRegularFile();
            String content = Files.readString(packageInfo, StandardCharsets.UTF_8);
            assertThat(content)
                    .contains("package " + PACKAGE_ROOT + "." + module + ";")
                    .contains("/**");
            assertThat(content.trim().length()).isGreaterThan(60);
        }
    }

    @Test
    void should_onlyAllowSkbOptionalSubpackageNamesWhenPresent() throws IOException {
        Set<String> standard = new LinkedHashSet<>(STANDARD_SUBPACKAGES);
        for (String module : listTopLevelModules()) {
            Path modulePath = MODULE_ROOT.resolve(module);
            Set<String> children = directoryChildren(modulePath);
            for (String child : children) {
                if (standard.contains(child) || OPTIONAL_SUBPACKAGES.contains(child)) {
                    continue;
                }
                if ("common".equals(module) && ALLOWED_EXTRA_COMMON_SUBPACKAGES.contains(child)) {
                    continue;
                }
                if ("config".equals(module) && standard.contains(child)) {
                    continue;
                }
                // Reject pluralized near-misses of optional SKB names.
                assertThat(child.toLowerCase(Locale.ROOT))
                        .as("Module '%s' has non-SKB optional-like subpackage '%s'", module, child)
                        .doesNotContain("policies")
                        .doesNotContain("validators")
                        .doesNotContain("commands")
                        .doesNotContain("queries")
                        .doesNotContain("integrations");
            }
        }
    }

    @Test
    void should_keepJavaSourcesInsideDeclaredModulePackages() throws IOException {
        List<String> violations = new ArrayList<>();
        for (Path javaFile : javaFilesUnder(MAIN_JAVA)) {
            String relative = MAIN_JAVA.relativize(javaFile).toString().replace('\\', '/');
            // Expect src/main/java/com/ikal/ops/...
            if (!relative.startsWith("com/ikal/ops/")) {
                violations.add(relative + " outside com/ikal/ops path");
                continue;
            }
            String declaration = packageDeclaration(javaFile);
            String expectedFromPath = pathToPackage(relative.substring(0, relative.lastIndexOf('/')));
            String actualPackage = declaration.substring("package ".length(), declaration.length() - 1).trim();
            if (!actualPackage.equals(expectedFromPath)) {
                violations.add(relative + " declares " + actualPackage + " but path implies " + expectedFromPath);
            }
        }
        assertThat(violations)
                .as("Java package declarations must match directory layout under com.ikal.ops")
                .isEmpty();
    }

    @Test
    void should_documentArchitectureTestsEnforceSkbV3PackageLayout() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String packageStructure = Files.readString(PACKAGE_STRUCTURE_DOC, StandardCharsets.UTF_8);

        assertThat(alignment)
                .contains("## Architecture tests enforce SKB v3 package layout")
                .contains("**Update architecture tests to enforce SKB v3 package layout.**");

        String alignmentNormalized = alignment.toLowerCase(Locale.ROOT);
        assertThat(alignmentNormalized)
                .contains("skb v3 package layout")
                .contains("architecture test")
                .contains("com.ikal.ops")
                .contains("standard subpackages");

        assertThat(packageStructure.toLowerCase(Locale.ROOT))
                .contains("architecture tests")
                .contains("skb v3 package layout");
    }

    @Test
    void should_includePackageLayoutEnforcementInAlignedChecklistAndQuickRules() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
        assertThat(alignment)
                .contains("updates architecture tests to enforce skb v3 package layout")
                .contains("**update architecture tests to enforce skb v3 package layout.**");
    }

    @Test
    void should_referenceSkbPackageRootAndStructureSections() throws IOException {
        String skb = Files.readString(SKB_V3, StandardCharsets.UTF_8);
        String skbLower = skb.toLowerCase(Locale.ROOT);

        assertThat(skbLower)
                .contains("package root")
                .contains("com.ikal.ops")
                .contains("package structure")
                .contains("standard module structure")
                .contains("active mvp modules")
                .contains("optional subpackages");
        // Explicit forbidden alternate root from SKB §6.2
        assertThat(skb).contains("Do not use com.Ikal.ops");
    }

    private static List<String> listTopLevelModules() throws IOException {
        try (Stream<Path> stream = Files.list(MODULE_ROOT)) {
            return stream
                    .filter(Files::isDirectory)
                    .map(path -> path.getFileName().toString())
                    .filter(name -> !name.startsWith("."))
                    .sorted()
                    .toList();
        }
    }

    private static Set<String> directoryChildren(Path directory) throws IOException {
        if (!Files.isDirectory(directory)) {
            return Set.of();
        }
        try (Stream<Path> stream = Files.list(directory)) {
            return stream
                    .filter(Files::isDirectory)
                    .map(path -> path.getFileName().toString())
                    .collect(Collectors.toCollection(LinkedHashSet::new));
        }
    }

    private static List<Path> javaFilesUnder(Path sourceRoot) throws IOException {
        try (Stream<Path> paths = Files.walk(sourceRoot)) {
            return paths
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".java"))
                    .toList();
        }
    }

    private static String packageDeclaration(Path javaFile) throws IOException {
        return Files.lines(javaFile)
                .filter(line -> line.startsWith("package "))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing package declaration: " + javaFile));
    }

    private static String pathToPackage(String slashPath) {
        return slashPath.replace('/', '.');
    }
}
