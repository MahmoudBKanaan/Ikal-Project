package com.ikal.ops.content.dto;

import com.ikal.ops.content.domain.ContactMessage;
import com.ikal.ops.content.domain.ContactMessageStatus;
import java.time.Instant;
import java.util.UUID;

public record ManagementContactMessageDetail(UUID id, String senderName, String senderPhone,
        String senderEmail, String subject, String messageBody, String sourcePage, String sourceApp,
        ContactMessageStatus status, Instant submittedAt, Instant createdAt, UUID resolvedBy,
        Instant resolvedAt, String resolutionNote) {
    public static ManagementContactMessageDetail from(ContactMessage message) {
        return new ManagementContactMessageDetail(message.getId(), message.getSenderName(),
                message.getSenderPhone(), message.getSenderEmail(), message.getSubject(),
                message.getMessageBody(), message.getSourcePage(), message.getSourceApp(),
                message.getStatus(), message.getSubmittedAt(), message.getCreatedAt(),
                message.getResolvedBy(), message.getResolvedAt(), message.getResolutionNote());
    }
}
