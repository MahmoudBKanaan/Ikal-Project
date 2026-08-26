package com.ikal.ops.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.*;
import org.junit.jupiter.api.*;

@Tag("unit")
class IntegrationManagementArchitectureTest {
    @Test
    void genericSupportControllerNoLongerOwnsIntegrationOperations() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/com/ikal/ops/mgmt/api/IfmSupportController.java"));
        assertThat(source).doesNotContain("/integrations/providers", "/integrations/accounts",
                "/integrations/outbox", "/integrations/inbox");
    }

    @Test
    void migrationScopesAccountsAndPersistsAuditableCommandsAndDeadLetters() throws Exception {
        String sql = Files.readString(Path.of(
                "src/main/resources/db/migration/V198__activate_integration_operations.sql"));
        assertThat(sql).contains("ikal_company_id", "integration_command_receipts",
                "dead_letter_reason", "last_error");
        String service = Files.readString(Path.of(
                "src/main/java/com/ikal/ops/integration/service/IntegrationManagementService.java"));
        assertThat(service).contains("integration.payload.raw.read")
                .contains("rawAuthorized ? event.getPayloadJson() : null");
    }
}
