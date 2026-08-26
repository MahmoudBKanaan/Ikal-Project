package com.ikal.ops.content.dto;

import com.ikal.ops.content.domain.ContactMessageStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * Restricted management search row. Sender identity, contact data, subject, and
 * message body stay on the on-demand detail projection.
 */
public record ManagementContactMessageSummary(
        UUID id,
        String sourcePage,
        String sourceApp,
        ContactMessageStatus status,
        Instant submittedAt) {
}
