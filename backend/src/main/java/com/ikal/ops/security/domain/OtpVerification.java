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
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.util.StringUtils;

/** SKB v3 OTP challenge. Only a one-way OTP hash is persisted. */
@Entity
@Table(name = "otp_verifications")
public class OtpVerification {

    public static final int DEFAULT_MAX_ATTEMPTS = 5;
    private static final Pattern ENCODED_OTP_HASH = Pattern.compile(
            "^(?:\\$argon2(?:id|i|d)\\$|\\$2[aby]\\$|\\{(?:argon2|bcrypt)\\}).+");

    public static final Set<String> ALLOWED_PURPOSES =
            Set.of("LOGIN", "REGISTER", "PASSWORD_RESET", "PHONE_VERIFY");

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "phone", nullable = false, length = 50)
    private String phone;

    @Column(name = "purpose", nullable = false, length = 50)
    private String purpose;

    @Column(name = "otp_hash", nullable = false, length = 512)
    private String otpHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "attempts", nullable = false)
    private int attempts;

    @Column(name = "max_attempts", nullable = false)
    private int maxAttempts;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private OtpStatus status;

    @Column(name = "ip_address", length = 64)
    private String ipAddress;

    protected OtpVerification() {
    }

    public OtpVerification(String phone, String purpose, String otpHash, Instant expiresAt, String ipAddress) {
        this(phone, purpose, otpHash, expiresAt, ipAddress, DEFAULT_MAX_ATTEMPTS);
    }

    public OtpVerification(
            String phone,
            String purpose,
            String otpHash,
            Instant expiresAt,
            String ipAddress,
            int maxAttempts) {
        this.phone = requireText(phone, "phone is required");
        this.purpose = requirePurpose(purpose);
        this.otpHash = requireOtpHash(otpHash);
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt is required");
        this.attempts = 0;
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be positive");
        }
        this.maxAttempts = maxAttempts;
        this.status = OtpStatus.PENDING;
        this.ipAddress = optionalText(ipAddress);
    }

    public void verify(Instant verifiedAt) {
        Instant now = Objects.requireNonNull(verifiedAt, "verifiedAt is required");
        requirePending();
        if (!now.isBefore(expiresAt)) {
            status = OtpStatus.EXPIRED;
            throw new IllegalStateException("OTP has expired");
        }
        status = OtpStatus.VERIFIED;
    }

    public void recordFailedAttempt() {
        requirePending();
        attempts++;
        if (attempts >= maxAttempts) {
            status = OtpStatus.LOCKED;
        }
    }

    public void expire(Instant now) {
        Objects.requireNonNull(now, "now is required");
        if (status == OtpStatus.PENDING && !now.isBefore(expiresAt)) {
            status = OtpStatus.EXPIRED;
        }
    }

    public boolean isExpiredAt(Instant now) {
        Instant timestamp = Objects.requireNonNull(now, "now is required");
        return !timestamp.isBefore(expiresAt);
    }

    public boolean isPending() {
        return status == OtpStatus.PENDING;
    }

    public boolean isTerminal() {
        return status == OtpStatus.VERIFIED || status == OtpStatus.EXPIRED || status == OtpStatus.LOCKED;
    }

    public UUID getId() {
        return id;
    }

    public String getPhone() {
        return phone;
    }

    public String getPurpose() {
        return purpose;
    }

    public String getOtpHash() {
        return otpHash;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public int getAttempts() {
        return attempts;
    }

    public int getMaxAttempts() {
        return maxAttempts;
    }

    public OtpStatus getStatus() {
        return status;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    private void requirePending() {
        if (!isPending()) {
            throw new IllegalStateException("OTP is not pending");
        }
    }

    private static String requirePurpose(String purpose) {
        String normalized = requireText(purpose, "purpose is required");
        if (!ALLOWED_PURPOSES.contains(normalized)) {
            throw new IllegalArgumentException("unsupported OTP purpose");
        }
        return normalized;
    }

    private static String requireOtpHash(String otpHash) {
        String normalized = requireText(otpHash, "otpHash is required");
        if (!ENCODED_OTP_HASH.matcher(normalized).matches()) {
            throw new IllegalArgumentException("otpHash must use an approved encoded hash format");
        }
        return normalized;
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
