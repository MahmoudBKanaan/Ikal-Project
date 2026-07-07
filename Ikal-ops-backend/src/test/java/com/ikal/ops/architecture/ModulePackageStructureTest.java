package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ModulePackageStructureTest {

    private static final Path MODULE_ROOT = Path.of("src/main/java/com/ikal/ops");
    private static final Set<String> STANDARD_SUBPACKAGES =
            Set.of("api", "domain", "dto", "event", "mapper", "repository", "service");

    @Test
    void allKnowledgeBaseModulesHaveStandardPackageStructure() {
        expectedModules().forEach((module, purpose) -> {
            Path modulePath = MODULE_ROOT.resolve(module);

            assertThat(modulePath)
                    .as("Module package for %s: %s", module, purpose)
                    .isDirectory();
            assertThat(STANDARD_SUBPACKAGES)
                    .as("Standard subpackages for module %s", module)
                    .allSatisfy(subpackage -> assertThat(modulePath.resolve(subpackage)).isDirectory());
        });
    }

    private static Map<String, String> expectedModules() {
        return Map.ofEntries(
                Map.entry("accounting", "accounting and finance"),
                Map.entry("analytics", "reporting and executive analytics"),
                Map.entry("attendance", "attendance tracking"),
                Map.entry("audit", "audit logging"),
                Map.entry("bottleneck", "operational bottlenecks"),
                Map.entry("brand", "brand hierarchy"),
                Map.entry("cashier", "cashier and POS operations"),
                Map.entry("complaint", "complaints"),
                Map.entry("coupon", "coupons"),
                Map.entry("crm", "customer relationship management"),
                Map.entry("delivery", "delivery operations"),
                Map.entry("devproject", "development project tracking"),
                Map.entry("file", "file management"),
                Map.entry("hr", "human resources"),
                Map.entry("integration", "external integrations"),
                Map.entry("inventory", "inventory"),
                Map.entry("kitchen", "kitchen operations"),
                Map.entry("legalentity", "legal entities"),
                Map.entry("loyalty", "loyalty"),
                Map.entry("marketing", "marketing"),
                Map.entry("menu", "menus and recipes"),
                Map.entry("notification", "notifications"),
                Map.entry("order", "orders"),
                Map.entry("organization", "organization foundation"),
                Map.entry("outlet", "outlets"),
                Map.entry("payroll", "payroll"),
                Map.entry("platformorder", "platform orders"),
                Map.entry("product", "products"),
                Map.entry("purchasing", "purchasing"),
                Map.entry("security", "security and access control"),
                Map.entry("social", "social channels"),
                Map.entry("vat", "VAT"),
                Map.entry("wallet", "wallet"),
                Map.entry("waste", "waste"),
                Map.entry("zatca", "ZATCA"));
    }
}
