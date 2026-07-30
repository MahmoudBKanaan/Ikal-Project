package com.ikal.ops.order.domain;

import com.ikal.ops.common.validation.DangerousHtmlDetection;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.util.StringUtils;

/**
 * Immutable contact snapshot for an order placed without a customer account.
 *
 * <p>This is deliberately not an {@code AppUser} or {@code Customer}; a guest order must not create
 * an identity implicitly. The future Order aggregate may store this snapshot when its nullable
 * {@code customerId} is absent (SKB v3 sections 20.1 and 20.5).
 */
public record GuestOrderCustomerData(String fullName, String phone, String email) {
    private static final int MAX_NAME_LENGTH = 255;
    private static final int MAX_PHONE_LENGTH = 50;
    private static final int MAX_EMAIL_LENGTH = 255;
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Z0-9-]+(?:\\.[A-Z0-9-]+)+$",
            Pattern.CASE_INSENSITIVE);

    public GuestOrderCustomerData {
        fullName = requirePlainText(fullName, "fullName", MAX_NAME_LENGTH);
        phone = requirePlainText(phone, "phone", MAX_PHONE_LENGTH);
        email = normalizeOptionalEmail(email);
    }

    public boolean hasEmail() {
        return email != null;
    }

    private static String requirePlainText(String value, String field, int maximumLength) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(field + " is required for a guest order");
        }
        String normalized = value.trim();
        if (normalized.length() > maximumLength
                || normalized.chars().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(normalized)) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return normalized;
    }

    private static String normalizeOptionalEmail(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (normalized.length() > MAX_EMAIL_LENGTH
                || normalized.chars().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(normalized)
                || !EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException("email is invalid");
        }
        return normalized;
    }
}
