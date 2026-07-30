package com.ikal.ops.notification;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class NotificationTemplateMigrationTest {

    @Test
    void migrationEnforcesUniqueBilingualMultiChannelTemplates() throws IOException {
        String migration;
        try (var stream = getClass().getResourceAsStream(
                "/db/migration/V123__create_notification_templates.sql")) {
            assertThat(stream).isNotNull();
            migration = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(migration)
                .contains("CREATE TABLE notification_templates")
                .contains("uk_notification_templates_code")
                .contains("ck_notification_templates_code_valid")
                .contains("'IN_APP', 'EMAIL', 'SMS', 'WHATSAPP', 'PUSH'")
                .contains("ck_notification_templates_status_valid")
                .contains("title_en VARCHAR(255) NOT NULL")
                .contains("title_ar VARCHAR(255) NOT NULL")
                .contains("body_en TEXT NOT NULL")
                .contains("body_ar TEXT NOT NULL")
                .contains("ix_notification_templates_channel_status_code");
    }
}
