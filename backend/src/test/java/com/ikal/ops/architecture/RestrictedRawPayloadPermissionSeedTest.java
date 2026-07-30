package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class RestrictedRawPayloadPermissionSeedTest {
    @Test
    void seedsDedicatedPermissionWithoutGrantingItToDefaultSystemAdmin() throws Exception {
        String permission = Files.readString(Path.of(
                "src/main/resources/db/migration/"
                        + "V114__seed_restricted_raw_payload_read_permission.sql"),
                StandardCharsets.UTF_8);
        String systemAdmin = Files.readString(Path.of(
                "src/main/resources/db/migration/V44__seed_security_default_system_admin_role.sql"),
                StandardCharsets.UTF_8);

        assertThat(permission)
                .contains("'integration.payload.raw.read'")
                .contains("'integration', 'payload_raw', 'read'")
                .contains("ON CONFLICT (code) DO UPDATE SET");
        assertThat(systemAdmin).doesNotContain("integration.payload.raw.read");
    }
}
