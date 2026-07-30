package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class CustomerSensitiveReadPermissionTest {

    @Test
    void seedsSensitiveReadPermissionWithoutAutomaticRoleGrant() throws Exception {
        String sql = Files.readString(Path.of(
                "src/main/resources/db/migration/V106__seed_customer_sensitive_read_permission.sql"));

        assertThat(sql).contains("'crm.customer.sensitive.read'");
        assertThat(sql).doesNotContain("role_permissions", "system_admin");
    }
}
