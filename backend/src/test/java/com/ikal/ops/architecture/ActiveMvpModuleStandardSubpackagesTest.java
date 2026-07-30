package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB §6.5: every active MVP module has standard subpackages
 * domain, repository, service, api, dto, mapper, and event.
 */
@Tag("unit")
class ActiveMvpModuleStandardSubpackagesTest {

    private static final Path MODULE_ROOT = Path.of("src", "main", "java", "com", "ikal", "ops");
    private static final Path ALIGNMENT_DOC = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");
    private static final Path PACKAGE_STRUCTURE_DOC = Path.of("docs", "architecture", "PACKAGE_STRUCTURE.md");
    private static final Path SKB_V3 = Path.of("Server knowledge base V3.txt");

    /** SKB §6.5 standard business-module subpackages. */
    private static final List<String> STANDARD_SUBPACKAGES =
            List.of("domain", "repository", "service", "api", "dto", "mapper", "event");

    /**
     * SKB §6.4 active MVP modules (package names). "hr basic", "notification basic", and
     * "integration basic" map to packages {@code hr}, {@code notification}, {@code integration}.
     */
    private static final Map<String, String> ACTIVE_MVP_MODULES = activeMvpModules();

    @Test
    void should_createStandardSubpackagesForEveryActiveMvpModule() {
        assertThat(MODULE_ROOT).isDirectory();

        ACTIVE_MVP_MODULES.forEach((module, purpose) -> {
            Path modulePath = MODULE_ROOT.resolve(module);
            assertThat(modulePath)
                    .as("Active MVP module '%s' (%s) must exist under com.ikal.ops", module, purpose)
                    .isDirectory();

            for (String subpackage : STANDARD_SUBPACKAGES) {
                assertThat(modulePath.resolve(subpackage))
                        .as(
                                "Active MVP module '%s' must have standard subpackage '%s' (SKB §6.5)",
                                module,
                                subpackage)
                        .isDirectory();
            }
        });
    }

    @Test
    void should_listAllSkbActiveMvpModulesInTestCoverage() {
        assertThat(ACTIVE_MVP_MODULES.keySet())
                .containsExactlyInAnyOrder(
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
                        "integration");
    }

    @Test
    void should_documentStandardSubpackagesForActiveMvpModules() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String packageStructure = Files.readString(PACKAGE_STRUCTURE_DOC, StandardCharsets.UTF_8);

        assertThat(alignment)
                .contains("## Active MVP standard subpackages")
                .contains(
                        "**Create standard subpackages for every active MVP module: `domain`, `repository`, `service`, `api`, `dto`, `mapper`, and `event`.**");

        String alignmentNormalized = alignment.toLowerCase(Locale.ROOT);
        assertThat(alignmentNormalized)
                .contains("domain")
                .contains("repository")
                .contains("service")
                .contains("api")
                .contains("dto")
                .contains("mapper")
                .contains("event")
                .contains("active mvp");

        assertThat(packageStructure)
                .contains("## Standard Module Layout")
                .contains("domain/")
                .contains("repository/")
                .contains("service/")
                .contains("api/")
                .contains("dto/")
                .contains("mapper/")
                .contains("event/");

        assertThat(packageStructure.toLowerCase(Locale.ROOT))
                .contains("create standard subpackages for every active mvp module");
    }

    @Test
    void should_includeStandardSubpackagesInAlignedChecklistAndQuickRules() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);

        assertThat(alignment)
                .contains(
                        "creates standard subpackages for every active mvp module: `domain`, `repository`, `service`, `api`, `dto`, `mapper`, and `event`")
                .contains(
                        "**create standard subpackages for every active mvp module: `domain`, `repository`, `service`, `api`, `dto`, `mapper`, and `event`.**");
    }

    @Test
    void should_listActiveMvpModulesInSkb() throws IOException {
        String skb = Files.readString(SKB_V3, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
        int start = skb.indexOf("active mvp modules");
        assertThat(start).isGreaterThanOrEqualTo(0);
        String slice = skb.substring(start, Math.min(skb.length(), start + 900));

        for (String token : List.of(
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
                "integration")) {
            assertThat(slice)
                    .as("SKB Active MVP modules section should mention %s", token)
                    .contains(token);
        }
    }

    private static Map<String, String> activeMvpModules() {
        Map<String, String> modules = new LinkedHashMap<>();
        modules.put("common", "shared foundation");
        modules.put("config", "application configuration");
        modules.put("security", "authentication and authorization");
        modules.put("audit", "audit and security events");
        modules.put("organization", "Ikal company / company-level org");
        modules.put("legalentity", "legal entities");
        modules.put("brand", "brands");
        modules.put("outlet", "outlets");
        modules.put("kitchen", "kitchens and brand kitchens");
        modules.put("product", "products");
        modules.put("menu", "menus");
        modules.put("order", "orders");
        modules.put("payment", "payments");
        modules.put("customer", "customers");
        modules.put("complaint", "complaints");
        modules.put("content", "public content");
        modules.put("recruitment", "recruitment");
        modules.put("hr", "HR basic");
        modules.put("notification", "notification basic");
        modules.put("file", "files");
        modules.put("integration", "integration basic");
        return modules;
    }
}
