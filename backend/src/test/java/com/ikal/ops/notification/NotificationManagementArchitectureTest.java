package com.ikal.ops.notification;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class NotificationManagementArchitectureTest {
    @Test
    void deliveryAttemptsAndLocalInboxAreDurableAndAppendOnly() throws Exception {
        String sql = Files.readString(Path.of(
                "src/main/resources/db/migration/V197__notification_delivery_center.sql"));
        assertThat(sql)
                .contains("CREATE TABLE notification_dispatches")
                .contains("CREATE TABLE notification_delivery_attempts")
                .contains("CREATE TABLE notification_local_inbox")
                .contains("notification delivery attempts are append-only")
                .contains("local notification inbox records are immutable");
    }

    @Test
    void genericManagementDocumentsNoLongerOwnNotificationTruth() throws Exception {
        String controller = Files.readString(Path.of(
                "src/main/java/com/ikal/ops/mgmt/api/IfmCompletenessController.java"));
        String service = Files.readString(Path.of(
                "src/main/java/com/ikal/ops/mgmt/service/ManagementDocumentService.java"));
        assertThat(controller).doesNotContain("/notifications/send", "NOTIFICATION_DELIVERY");
        assertThat(service).doesNotContain("\"NOTIFICATION_SEND\"", "\"NOTIFICATION_DELIVERY\"");
    }
}
