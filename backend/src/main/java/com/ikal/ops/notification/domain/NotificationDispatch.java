package com.ikal.ops.notification.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "notification_dispatches")
public class NotificationDispatch extends IkalScopedEntity {
    @Column(name = "notification_id", nullable = false, updatable = false)
    private UUID notificationId;
    @Column(name = "template_id", nullable = false, updatable = false)
    private UUID templateId;
    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false, updatable = false, length = 30)
    private NotificationChannel channel;
    @Column(name = "locale", nullable = false, updatable = false, length = 2)
    private String locale;
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private NotificationDispatchStatus status;
    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;
    @Column(name = "last_error", length = 1000)
    private String lastError;
    @Column(name = "sent_at")
    private Instant sentAt;

    protected NotificationDispatch() {}

    public NotificationDispatch(UUID companyId, UUID notificationId, UUID templateId,
            NotificationChannel channel, String locale) {
        super(companyId);
        this.notificationId = Objects.requireNonNull(notificationId);
        this.templateId = Objects.requireNonNull(templateId);
        this.channel = Objects.requireNonNull(channel);
        this.locale = normalizeLocale(locale);
        this.status = NotificationDispatchStatus.PENDING;
    }

    public void recordSent(Instant at) {
        requireRetryable();
        attemptCount++;
        status = NotificationDispatchStatus.SENT;
        sentAt = Objects.requireNonNull(at);
        lastError = null;
    }

    public void recordFailure(String error) {
        requireRetryable();
        attemptCount++;
        status = NotificationDispatchStatus.FAILED;
        sentAt = null;
        lastError = safeError(error);
    }

    private void requireRetryable() {
        if (status == NotificationDispatchStatus.SENT) {
            throw new IllegalStateException("successful notification delivery cannot be retried");
        }
    }

    private static String normalizeLocale(String value) {
        if (value == null || (!value.equalsIgnoreCase("ar") && !value.equalsIgnoreCase("en"))) {
            throw new IllegalArgumentException("locale must be ar or en");
        }
        return value.toLowerCase(java.util.Locale.ROOT);
    }

    private static String safeError(String value) {
        if (value == null || value.isBlank()) return "notification delivery failed";
        String normalized = value.trim();
        return normalized.substring(0, Math.min(1000, normalized.length()));
    }

    public UUID getNotificationId() { return notificationId; }
    public UUID getTemplateId() { return templateId; }
    public NotificationChannel getChannel() { return channel; }
    public String getLocale() { return locale; }
    public NotificationDispatchStatus getStatus() { return status; }
    public int getAttemptCount() { return attemptCount; }
    public String getLastError() { return lastError; }
    public Instant getSentAt() { return sentAt; }
}
