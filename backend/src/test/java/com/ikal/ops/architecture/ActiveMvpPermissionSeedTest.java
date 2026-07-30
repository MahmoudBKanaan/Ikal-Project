package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class ActiveMvpPermissionSeedTest {

    private static final Path SEED =
            Path.of("src/main/resources/db/migration/V42__seed_security_active_mvp_permissions.sql");
    private static final List<String> REQUIRED_CODES = List.of(
            "config.read",
            "security.user.read",
            "audit.event.read",
            "organization.company.read",
            "legal_entity.read",
            "brand.read",
            "outlet.read",
            "kitchen.read",
            "product.read",
            "menu.read",
            "orders.order.read",
            "payment.read",
            "customer.read",
            "complaint.read",
            "content.read",
            "recruitment.read",
            "hr.employee.read",
            "notification.read",
            "file.read",
            "integration.provider.read");

    @Test
    void activeMvpModulesHaveDefaultGenericPermissionCodes() throws IOException {
        String sql = Files.readString(SEED, StandardCharsets.UTF_8);

        assertThat(SEED).exists().isRegularFile();
        for (String code : REQUIRED_CODES) {
            assertThat(sql).as("Missing active MVP permission %s", code).contains("'" + code + "'");
        }
        assertThat(sql)
                .contains("description_ar")
                .contains("ON CONFLICT (code) DO UPDATE SET")
                .doesNotContain("SH’Hala", "SHabab", "CheesyPal", "Luqma")
                .doesNotContain("INSERT INTO role_permissions")
                .doesNotContain("INSERT INTO user_roles");
    }
}
