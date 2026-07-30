package com.ikal.ops.security.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import com.ikal.ops.common.search.ArabicSearchNormalizer;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

@Entity
@Table(name = "app_users")
public class AppUser extends IkalScopedEntity {

    @Column(name = "email", nullable = false, length = 255)
    private String email;

    @Column(name = "phone", length = 50)
    private String phone;

    @Column(name = "display_name", nullable = false, length = 255)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(name = "user_type", nullable = false, length = 50)
    private UserType userType;

    /**
     * SKB §8.6 normalized display-name search key (customers/employees foundation).
     *
     * <p><strong>Add normalized search columns where SKB v3 requires Arabic search.</strong>
     */
    @Column(name = "normalized_search_text")
    private String normalizedSearchText;

    /**
     * SKB §8.6 normalized phone search key (orders by phone; Western digits).
     */
    @Column(name = "normalized_phone_search_text")
    private String normalizedPhoneSearchText;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private UserStatus status;

    @Column(name = "mfa_enabled", nullable = false)
    private boolean mfaEnabled;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts;

    @Column(name = "login_locked_until")
    private Instant loginLockedUntil;

    protected AppUser() {
    }

    public AppUser(UUID ikalCompanyId, String email, String displayName) {
        this(ikalCompanyId, email, displayName, UserType.INTERNAL);
    }

    public AppUser(
            UUID ikalCompanyId,
            String email,
            String displayName,
            UserType userType) {
        super(ikalCompanyId);
        this.email = requireText(email, "email is required");
        this.displayName = requireText(displayName, "displayName is required");
        this.userType = Objects.requireNonNull(userType, "userType is required");
        this.status = UserStatus.ACTIVE;
        this.mfaEnabled = false;
        this.failedLoginAttempts = 0;
        refreshNormalizedSearchText();
        refreshNormalizedPhoneSearchText();
    }

    public void activate() {
        this.status = UserStatus.ACTIVE;
    }

    public void disable(String reason) {
        requireText(reason, "reason is required");
        this.status = UserStatus.DISABLED;
    }

    public void enableMfa() {
        this.mfaEnabled = true;
    }

    public void disableMfa() {
        this.mfaEnabled = false;
    }

    public void recordLogin(Instant loginAt) {
        this.lastLoginAt = Objects.requireNonNull(loginAt, "loginAt is required");
        this.failedLoginAttempts = 0;
        this.loginLockedUntil = null;
    }

    public boolean recordFailedLogin(Instant failedAt, int maximumFailures, java.time.Duration lockDuration) {
        Instant timestamp = Objects.requireNonNull(failedAt, "failedAt is required");
        if (maximumFailures < 1) throw new IllegalArgumentException("maximumFailures must be positive");
        if (lockDuration == null || lockDuration.isZero() || lockDuration.isNegative()) {
            throw new IllegalArgumentException("lockDuration must be positive");
        }
        failedLoginAttempts++;
        if (failedLoginAttempts >= maximumFailures) {
            loginLockedUntil = timestamp.plus(lockDuration);
            return true;
        }
        return false;
    }

    public boolean isLoginLockedAt(Instant now) {
        Instant timestamp = Objects.requireNonNull(now, "now is required");
        return loginLockedUntil != null && timestamp.isBefore(loginLockedUntil);
    }

    public void changeDisplayName(String displayName) {
        this.displayName = requireText(displayName, "displayName is required");
        refreshNormalizedSearchText();
    }

    public void changePhone(String phone) {
        this.phone = StringUtils.hasText(phone) ? phone.trim() : null;
        refreshNormalizedPhoneSearchText();
    }

    public void refreshNormalizedSearchText() {
        this.normalizedSearchText = ArabicSearchNormalizer.normalizeForSearch(displayName);
    }

    public void refreshNormalizedPhoneSearchText() {
        this.normalizedPhoneSearchText =
                phone == null ? null : ArabicSearchNormalizer.normalizeForPhoneOrOrderSearch(phone);
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getDisplayName() {
        return displayName;
    }

    public UserType getUserType() {
        return userType;
    }

    public String getNormalizedSearchText() {
        return normalizedSearchText;
    }

    public String getNormalizedPhoneSearchText() {
        return normalizedPhoneSearchText;
    }

    public UserStatus getStatus() {
        return status;
    }

    public boolean isMfaEnabled() {
        return mfaEnabled;
    }

    public Instant getLastLoginAt() {
        return lastLoginAt;
    }

    public int getFailedLoginAttempts() { return failedLoginAttempts; }
    public Instant getLoginLockedUntil() { return loginLockedUntil; }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
