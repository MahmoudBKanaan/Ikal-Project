package com.ikal.ops.platformorder;

import static org.assertj.core.api.Assertions.assertThat;
import java.nio.file.*;
import java.util.List;
import org.junit.jupiter.api.*;

@Tag("unit")
class PlatformOrderApiContractTest {
    @Test void exposesTheFiveKbOperationsWithStableIds() throws Exception {
        String management=Files.readString(Path.of("src/main/java/com/ikal/ops/platformorder/api/PlatformOrderManagementController.java"));
        String webhook=Files.readString(Path.of("src/main/java/com/ikal/ops/platformorder/api/PlatformOrderWebhookController.java"));
        List.of("searchPlatformOrders","getPlatformOrderPayload","mapPlatformOrderPayload",
                "reprocessPlatformOrderPayload").forEach(id ->
                assertThat(management).contains("operationId = \""+id+"\""));
        assertThat(webhook).contains("operationId = \"receivePlatformOrderWebhook\"")
                .contains("Idempotency-Key","X-Platform-Sequence","X-Platform-Signature");
        assertThat(management.split("@RequestHeader\\(\"Idempotency-Key\"\\)",-1)).hasSize(3);
    }
}
