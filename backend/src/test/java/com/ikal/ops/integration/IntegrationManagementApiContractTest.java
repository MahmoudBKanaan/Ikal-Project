package com.ikal.ops.integration;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.*;
import java.util.List;
import org.junit.jupiter.api.*;

@Tag("unit")
class IntegrationManagementApiContractTest {
    @Test
    void exposesKbOperationsAndRestrictedDetailContractsWithStableIds() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/com/ikal/ops/integration/api/IntegrationManagementController.java"));
        List<String> ids = List.of("searchIntegrationProviders", "searchIntegrationAccounts",
                "createIntegrationAccount", "updateIntegrationAccount",
                "getIntegrationProviderHealth", "searchIntegrationOutbox",
                "getIntegrationOutboxEvent", "retryIntegrationOutboxEvent",
                "deadLetterIntegrationOutboxEvent", "searchIntegrationInbox",
                "getIntegrationInboxEvent");
        ids.forEach(id -> assertThat(source).contains("operationId = \"" + id + "\""));
        assertThat(source).contains("integration.read", "integration.manage", "platform_order.manage");
        assertThat(source).contains("@PreAuthorize(READ_ACCESS)", "@PreAuthorize(MANAGE_ACCESS)");
        assertThat(source.split("@RequestHeader\\(\"Idempotency-Key\"\\)", -1)).hasSize(5);
    }
}
