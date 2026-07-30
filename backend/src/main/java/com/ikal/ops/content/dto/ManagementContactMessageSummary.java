package com.ikal.ops.content.dto;

import com.ikal.ops.content.domain.ContactMessageStatus;
import java.time.Instant;
import java.util.UUID;

/** Restricted management search row containing only contact-triage fields. */
public record ManagementContactMessageSummary(
        UUID id,
        String senderName,
        String senderPhone,
        String senderEmail,
        String subject,
        String messageBody,
        String sourcePage,
        String sourceApp,
        ContactMessageStatus status,
        Instant submittedAt,
        Instant createdAt) {
}
