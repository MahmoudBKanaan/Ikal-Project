package com.ikal.ops.content.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class ContactMessageManagementSecurityContractTest {

    @Test
    void securityFilterChainAndPermissionCatalogRequireDedicatedReadPermission() throws Exception {
        String securityConfig = Files.readString(Path.of(
                "src/main/java/com/ikal/ops/security/SecurityConfig.java"), StandardCharsets.UTF_8);
        String permissionMigration = Files.readString(Path.of(
                "src/main/resources/db/migration/V138__seed_contact_message_read_permission.sql"),
                StandardCharsets.UTF_8);

        assertThat(securityConfig)
                .contains("HttpMethod.GET, \"/api/v1/content/contact-messages\"")
                .contains(".hasAuthority(\"content.contact_message.read\")");
        assertThat(permissionMigration)
                .contains("'content.contact_message.read'")
                .contains("'content',")
                .contains("'contact_message',")
                .contains("'read',");
    }
}
