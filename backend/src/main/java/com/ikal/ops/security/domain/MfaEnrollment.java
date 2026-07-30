package com.ikal.ops.security.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/** MFA enrollment metadata. Secret material remains outside the application database. */
@Entity
@Table(name = "mfa_enrollments")
public class MfaEnrollment {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "method", nullable = false, updatable = false, length = 50)
    private MfaMethod method;

    @Column(name = "credential_secret_ref", nullable = false, length = 512)
    private String credentialSecretRef;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private MfaEnrollmentStatus status;

    @Column(name = "enrolled_at", nullable = false, updatable = false)
    private Instant enrolledAt;

    @Column(name = "verified_at")
    private Instant verifiedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    protected MfaEnrollment() {
    }

    public MfaEnrollment(
            UUID userId, MfaMethod method, String credentialSecretRef, Instant enrolledAt) {
        this.userId = Objects.requireNonNull(userId, "userId is required");
        this.method = Objects.requireNonNull(method, "method is required");
        this.credentialSecretRef = requireReference(credentialSecretRef);
        this.enrolledAt = Objects.requireNonNull(enrolledAt, "enrolledAt is required");
        this.status = MfaEnrollmentStatus.PENDING;
    }

    public void activate(Instant verifiedAt) {
        if (status != MfaEnrollmentStatus.PENDING) throw new IllegalStateException("MFA enrollment is not pending");
        Instant timestamp = Objects.requireNonNull(verifiedAt, "verifiedAt is required");
        if (timestamp.isBefore(enrolledAt)) throw new IllegalArgumentException("verifiedAt is before enrolledAt");
        this.verifiedAt = timestamp;
        this.status = MfaEnrollmentStatus.ACTIVE;
    }

    public void revoke(Instant revokedAt) {
        if (status == MfaEnrollmentStatus.REVOKED) throw new IllegalStateException("MFA enrollment is revoked");
        Instant timestamp = Objects.requireNonNull(revokedAt, "revokedAt is required");
        if (timestamp.isBefore(enrolledAt)) throw new IllegalArgumentException("revokedAt is before enrolledAt");
        this.revokedAt = timestamp;
        this.status = MfaEnrollmentStatus.REVOKED;
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public MfaMethod getMethod() { return method; }
    public String getCredentialSecretRef() { return credentialSecretRef; }
    public MfaEnrollmentStatus getStatus() { return status; }
    public Instant getEnrolledAt() { return enrolledAt; }
    public Instant getVerifiedAt() { return verifiedAt; }
    public Instant getRevokedAt() { return revokedAt; }

    private static String requireReference(String value) {
        if (!StringUtils.hasText(value)) throw new IllegalArgumentException("credentialSecretRef is required");
        String reference = value.trim();
        if (!reference.startsWith("secret://")) {
            throw new IllegalArgumentException("credentialSecretRef must be an external secret reference");
        }
        return reference;
    }
}
