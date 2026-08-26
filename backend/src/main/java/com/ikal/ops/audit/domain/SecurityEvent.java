package com.ikal.ops.audit.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.util.StringUtils;

@Entity
@Table(name = "security_events")
public class SecurityEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "ikal_company_id", nullable = false, updatable = false)
    private UUID ikalCompanyId;

    @Column(name = "actor_user_id", updatable = false)
    private UUID actorUserId;

    @Column(name = "event_type", nullable = false, length = 180, updatable = false)
    private String eventType;

    @Column(name = "risk_level", nullable = false, length = 50, updatable = false)
    private String riskLevel;

    @Column(name = "ip_address", length = 80, updatable = false)
    private String ipAddress;

    @Column(name = "user_agent", updatable = false)
    private String userAgent;

    @Column(name = "request_id", updatable = false)
    private UUID requestId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "details_json", columnDefinition = "jsonb", updatable = false)
    private String detailsJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "resolved_by")
    private UUID resolvedBy;

    @Column(name = "resolution_reason", length = 500)
    private String resolutionReason;

    protected SecurityEvent() {
    }

    public SecurityEvent(UUID ikalCompanyId, UUID actorUserId, String eventType, String riskLevel) {
        this.ikalCompanyId = Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        this.actorUserId = actorUserId;
        this.eventType = requireText(eventType, "eventType is required");
        this.riskLevel = requireText(riskLevel, "riskLevel is required");
    }

    public void attachRequest(String ipAddress, String userAgent, UUID requestId) {
        this.ipAddress = optionalText(ipAddress);
        this.userAgent = optionalText(userAgent);
        this.requestId = requestId;
    }

    public void attachDetails(String detailsJson) {
        this.detailsJson = AuditDetailsMasker.mask(detailsJson);
    }

    public void markResolved(UUID resolvedBy, String reason) {
        if (isResolved()) {
            throw new IllegalStateException("Security event is already resolved");
        }
        UUID resolver = Objects.requireNonNull(resolvedBy, "resolvedBy is required");
        String normalizedReason = requireResolutionReason(reason);
        this.resolvedBy = resolver;
        this.resolutionReason = normalizedReason;
        this.resolvedAt = Instant.now();
    }

    public boolean isResolved() {
        return resolvedAt != null;
    }

    public UUID getId() {
        return id;
    }

    public UUID getIkalCompanyId() {
        return ikalCompanyId;
    }

    public UUID getActorUserId() {
        return actorUserId;
    }

    public String getEventType() {
        return eventType;
    }

    public String getRiskLevel() {
        return riskLevel;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public UUID getRequestId() {
        return requestId;
    }

    public String getDetailsJson() {
        return detailsJson;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public UUID getResolvedBy() {
        return resolvedBy;
    }

    public String getResolutionReason() {
        return resolutionReason;
    }

    @PrePersist
    protected void prePersist() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    private static String optionalText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private static String requireResolutionReason(String value) {
        String reason = requireText(value, "resolution reason is required");
        if (reason.length() < 3 || reason.length() > 500) {
            throw new IllegalArgumentException("resolution reason must be 3-500 characters");
        }
        return reason;
    }
}
