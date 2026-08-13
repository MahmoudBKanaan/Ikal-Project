package com.ikal.ops.customer.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import com.ikal.ops.common.search.ArabicSearchNormalizer;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.Objects;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.util.StringUtils;

/** SKB v3 customer profile, separated from authentication identities. */
@Entity
@Table(name = "customers")
public class Customer extends IkalScopedEntity {
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Z0-9-]+(?:\\.[A-Z0-9-]+)+$",
            Pattern.CASE_INSENSITIVE);

    @Column(name = "app_user_id", unique = true)
    private UUID appUserId;

    @Column(name = "full_name", nullable = false, length = 255)
    private String fullName;

    @Column(name = "normalized_search_text", nullable = false, columnDefinition = "TEXT")
    private String normalizedSearchText;

    @Column(name = "phone", nullable = false, length = 50)
    private String phone;

    @Column(name = "normalized_phone_search_text", insertable = false, updatable = false)
    private String normalizedPhoneSearchText;

    @Column(name = "email", length = 255)
    private String email;

    @Column(name = "profile_image_file_id")
    private UUID profileImageFileId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private CustomerStatus status;

    protected Customer() {
    }

    public Customer(UUID ikalCompanyId, UUID appUserId, String fullName, String phone, String email) {
        super(ikalCompanyId);
        this.appUserId = appUserId;
        this.fullName = requirePlainText(fullName, "fullName", 255);
        refreshNormalizedSearchText();
        this.phone = requirePlainText(phone, "phone", 50);
        this.email = normalizeEmail(email);
        this.status = CustomerStatus.PENDING_VERIFICATION;
    }

    public void updateProfile(String fullName, String phone, String email) {
        String updatedName = requirePlainText(fullName, "fullName", 255);
        String updatedPhone = requirePlainText(phone, "phone", 50);
        String updatedEmail = normalizeEmail(email);
        this.fullName = updatedName;
        refreshNormalizedSearchText();
        this.phone = updatedPhone;
        this.email = updatedEmail;
    }

    public void replaceProfileImage(UUID fileId) {
        this.profileImageFileId = Objects.requireNonNull(fileId, "fileId is required");
    }

    public void attachAppUser(UUID appUserId) {
        UUID identity = Objects.requireNonNull(appUserId, "appUserId is required");
        if (this.appUserId != null && !this.appUserId.equals(identity)) {
            throw new IllegalStateException("customer is already linked to an app user");
        }
        this.appUserId = identity;
    }

    public void activate() {
        transitionTo(CustomerStatus.ACTIVE);
    }

    public void deactivate() {
        if (status == CustomerStatus.BLOCKED) {
            throw new IllegalStateException("blocked customer must be explicitly unblocked");
        }
        transitionTo(CustomerStatus.INACTIVE);
    }

    public void block() {
        transitionTo(CustomerStatus.BLOCKED);
    }

    /** Removes a block without silently restoring account access. */
    public void unblock() {
        if (status != CustomerStatus.BLOCKED) {
            throw new IllegalStateException("only a blocked customer can be unblocked");
        }
        transitionTo(CustomerStatus.INACTIVE);
    }

    public UUID getAppUserId() { return appUserId; }
    public boolean hasAppUser() { return appUserId != null; }
    public String getFullName() { return fullName; }
    public String getNormalizedSearchText() { return normalizedSearchText; }
    public String getPhone() { return phone; }
    public String getNormalizedPhoneSearchText() { return normalizedPhoneSearchText; }
    public String getEmail() { return email; }
    public UUID getProfileImageFileId() { return profileImageFileId; }
    public CustomerStatus getStatus() { return status; }
    public boolean isActive() { return status == CustomerStatus.ACTIVE; }
    public boolean isBlocked() { return status == CustomerStatus.BLOCKED; }

    public void refreshNormalizedSearchText() {
        normalizedSearchText = ArabicSearchNormalizer.normalizeForSearch(fullName);
    }

    private void transitionTo(CustomerStatus target) {
        Objects.requireNonNull(target, "target status is required");
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException(
                    "Customer cannot transition from " + status + " to " + target);
        }
        status = target;
    }

    private static String requirePlainText(String value, String field, int maximumLength) {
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

    private static String normalizeEmail(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (normalized.length() > 255
                || normalized.chars().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(normalized)
                || !EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException("email is invalid");
        }
        return normalized;
    }
}
