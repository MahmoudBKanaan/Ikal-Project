package com.ikal.ops.notification;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class NotificationMigrationTest {

    @Test
    void migrationEnforcesRecipientBilingualStateAndLifecycleConstraints() throws IOException {
        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V122__create_notifications.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(migration)
                .contains("CREATE TABLE notifications")
                .contains("recipient_user_id UUID NOT NULL REFERENCES app_users(id)")
                .contains("title_en VARCHAR(255) NOT NULL")
                .contains("title_ar VARCHAR(255) NOT NULL")
                .contains("message_en TEXT NOT NULL")
                .contains("message_ar TEXT NOT NULL")
                .contains("ck_notifications_type_valid")
                .contains("ck_notifications_status_valid")
                .contains("ck_notifications_read_state")
                .contains("read_at >= created_at")
                .contains("ix_notifications_recipient_created")
                .contains("ix_notifications_recipient_unread");
    }
}
