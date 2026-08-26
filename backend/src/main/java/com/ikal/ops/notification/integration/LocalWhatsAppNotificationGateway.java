package com.ikal.ops.notification.integration;

import java.sql.Timestamp;
import java.time.Clock;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Local provider-compatible WhatsApp inbox. It is intentionally unavailable outside local/dev. */
@Component
@Profile({"dev", "local"})
public class LocalWhatsAppNotificationGateway implements WhatsAppNotificationGateway {
    private final JdbcTemplate jdbc;
    private final Clock clock;

    public LocalWhatsAppNotificationGateway(JdbcTemplate jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    @Override
    public void deliver(WhatsAppNotificationRequest request) {
        try {
            jdbc.update("""
                    INSERT INTO whatsapp_local_inbox
                        (message_id, recipient_reference_id, destination, template_code,
                         locale, message, received_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """, request.messageId(), request.recipientReferenceId(),
                    request.destination(), request.templateCode(), request.locale(),
                    request.message(), Timestamp.from(clock.instant()));
        } catch (DuplicateKeyException ignored) {
            // The provider contract is idempotent by message_id.
        }
    }
}
