package com.ikal.ops.notification.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/** Bilingual user-owned notification aggregate defined by SKB v3 section 26.1. */
@Entity
@Table(name = "notifications")
public class Notification extends BaseEntity {
    @Column(name = "recipient_user_id", nullable = false, updatable = false)
    private UUID recipientUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, updatable = false, length = 50)
    private NotificationType type;

    @Column(name = "title_en", nullable = false, updatable = false, length = 255)
    private String titleEn;

    @Column(name = "title_ar", nullable = false, updatable = false, length = 255)
    private String titleAr;

    @Column(name = "message_en", nullable = false, updatable = false, columnDefinition = "TEXT")
    private String messageEn;

    @Column(name = "message_ar", nullable = false, updatable = false, columnDefinition = "TEXT")
    private String messageAr;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private NotificationStatus status;

    @Column(name = "read_at")
    private Instant readAt;

    protected Notification() {
    }

    public Notification(UUID recipientUserId, NotificationType type,
            String titleEn, String titleAr, String messageEn, String messageAr) {
        this.recipientUserId = Objects.requireNonNull(
                recipientUserId, "recipientUserId is required");
        this.type = Objects.requireNonNull(type, "type is required");
        this.titleEn = requireText(titleEn, "titleEn", 255);
        this.titleAr = requireText(titleAr, "titleAr", 255);
        this.messageEn = requireText(messageEn, "messageEn", 4000);
        this.messageAr = requireText(messageAr, "messageAr", 4000);
        this.status = NotificationStatus.UNREAD;
    }

    public void markRead(Instant occurredAt) {
        Instant readTime = Objects.requireNonNull(occurredAt, "occurredAt is required");
        if (status == NotificationStatus.READ) {
            return;
        }
        if (createdAt != null && readTime.isBefore(createdAt)) {
            throw new IllegalArgumentException("readAt cannot be before createdAt");
        }
        status = NotificationStatus.READ;
        readAt = readTime;
    }

    public boolean belongsToRecipient(UUID userId) {
        return recipientUserId.equals(userId);
    }

    public UUID getRecipientUserId() { return recipientUserId; }
    public NotificationType getType() { return type; }
    public String getTitleEn() { return titleEn; }
    public String getTitleAr() { return titleAr; }
    public String getMessageEn() { return messageEn; }
    public String getMessageAr() { return messageAr; }
    public NotificationStatus getStatus() { return status; }
    public Instant getReadAt() { return readAt; }

    private static String requireText(String value, String field, int maximumLength) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(field + " is required");
        }
        String normalized = value.trim();
        if (normalized.codePointCount(0, normalized.length()) > maximumLength
                || normalized.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(normalized)) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return normalized;
    }
}
