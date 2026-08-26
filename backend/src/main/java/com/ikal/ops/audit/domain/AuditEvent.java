package com.ikal.ops.audit.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.util.StringUtils;

@Entity
@Table(name = "audit_events")
public class AuditEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "ikal_company_id", updatable = false)
    private UUID ikalCompanyId;

    @Column(name = "legal_entity_id", updatable = false)
    private UUID legalEntityId;

    @Column(name = "brand_id", updatable = false)
    private UUID brandId;

    @Column(name = "actor_user_id", updatable = false)
    private UUID actorUserId;

    @Column(name = "action", nullable = false, length = 180, updatable = false)
    private String action;

    @Column(name = "resource_type", length = 180, updatable = false)
    private String resourceType;

    @Column(name = "resource_id", updatable = false)
    private UUID resourceId;

    @Column(name = "ip_address", length = 80, updatable = false)
    private String ipAddress;

    @Column(name = "user_agent", updatable = false)
    private String userAgent;

    @Column(name = "request_id", updatable = false)
    private UUID requestId;

    @Column(name = "correlation_id", length = 180, updatable = false)
    private String correlationId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "details_json", columnDefinition = "jsonb", updatable = false)
    private String detailsJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected AuditEvent() {
    }

    public AuditEvent(
            UUID ikalCompanyId,
            UUID legalEntityId,
            UUID brandId,
            UUID actorUserId,
            String action,
            String resourceType,
            UUID resourceId) {
        this.ikalCompanyId = ikalCompanyId;
        this.legalEntityId = legalEntityId;
        this.brandId = brandId;
        this.actorUserId = actorUserId;
        this.action = requireText(action, "action is required");
        this.resourceType = optionalText(resourceType);
        this.resourceId = resourceId;
    }

    public AuditEvent(
            UUID ikalCompanyId,
            UUID legalEntityId,
            UUID actorUserId,
            String action,
            String resourceType,
            UUID resourceId) {
        this(ikalCompanyId, legalEntityId, null, actorUserId, action, resourceType, resourceId);
    }

    public void attachRequest(String ipAddress, String userAgent, UUID requestId) {
        attachRequest(ipAddress, userAgent, requestId, requestId == null ? null : requestId.toString());
    }

    public void attachRequest(String ipAddress, String userAgent, UUID requestId, String correlationId) {
        this.ipAddress = optionalText(ipAddress);
        this.userAgent = optionalText(userAgent);
        this.requestId = requestId;
        this.correlationId = optionalText(correlationId);
    }

    public void attachDetails(String detailsJson) {
        this.detailsJson = AuditDetailsMasker.mask(detailsJson);
    }

    public UUID getId() {
        return id;
    }

    public UUID getIkalCompanyId() {
        return ikalCompanyId;
    }

    public UUID getLegalEntityId() {
        return legalEntityId;
    }

    public UUID getBrandId() {
        return brandId;
    }

    public UUID getActorUserId() {
        return actorUserId;
    }

    public String getAction() {
        return action;
    }

    public String getResourceType() {
        return resourceType;
    }

    public UUID getResourceId() {
        return resourceId;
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

    public String getCorrelationId() {
        return correlationId;
    }

    public String getDetailsJson() {
        return detailsJson;
    }

    public Instant getCreatedAt() {
        return createdAt;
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
}
