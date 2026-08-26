package com.ikal.ops.notification;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class NotificationManagementApiContractTest {
    private static final Path CONTROLLER = Path.of(
            "src/main/java/com/ikal/ops/notification/api/NotificationTemplateManagementController.java");

    @Test
    void exposesAllNineKbNotificationOperationsWithStableIds() throws Exception {
        String source = Files.readString(CONTROLLER);
        List<String> ids = List.of("searchNotificationTemplates", "createNotificationTemplate",
                "getNotificationTemplate", "updateNotificationTemplate",
                "previewNotificationTemplate", "sendNotification", "searchNotifications",
                "getNotificationDeliveries", "retryNotificationDelivery");
        ids.forEach(id -> assertThat(source).contains("operationId = \"" + id + "\""));
        assertThat(source).contains("notification.template.manage", "notification.send");
        assertThat(source.split("@PreAuthorize\\(TEMPLATE_ACCESS\\)", -1)).hasSize(6);
        assertThat(source.split("@PreAuthorize\\(SEND_ACCESS\\)", -1)).hasSize(3);
        assertThat(source.split("@PreAuthorize\\(HISTORY_ACCESS\\)", -1)).hasSize(3);
        assertThat(source.split("@RequestHeader\\(\"Idempotency-Key\"\\)", -1)).hasSize(6);
    }
}
