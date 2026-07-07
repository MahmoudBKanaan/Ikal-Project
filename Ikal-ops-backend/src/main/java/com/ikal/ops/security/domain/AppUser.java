package com.ikal.ops.security.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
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

    @Column(name = "identity_provider_subject", nullable = false, unique = true, length = 255)
    private String identityProviderSubject;

    @Column(name = "email", nullable = false, length = 255)
    private String email;

    @Column(name = "phone", length = 50)
    private String phone;

    @Column(name = "display_name", nullable = false, length = 255)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private UserStatus status;

    @Column(name = "mfa_enabled", nullable = false)
    private boolean mfaEnabled;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    protected AppUser() {
    }

    public AppUser(UUID ikalCompanyId, String identityProviderSubject, String email, String displayName) {
        super(ikalCompanyId);
        this.identityProviderSubject = requireText(identityProviderSubject, "identityProviderSubject is required");
        this.email = requireText(email, "email is required");
        this.displayName = requireText(displayName, "displayName is required");
        this.status = UserStatus.ACTIVE;
        this.mfaEnabled = false;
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
    }

    public void changeDisplayName(String displayName) {
        this.displayName = requireText(displayName, "displayName is required");
    }

    public void changePhone(String phone) {
        this.phone = StringUtils.hasText(phone) ? phone.trim() : null;
    }

    public String getIdentityProviderSubject() {
        return identityProviderSubject;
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

    public UserStatus getStatus() {
        return status;
    }

    public boolean isMfaEnabled() {
        return mfaEnabled;
    }

    public Instant getLastLoginAt() {
        return lastLoginAt;
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
