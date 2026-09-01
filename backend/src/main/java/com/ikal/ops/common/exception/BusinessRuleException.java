package com.ikal.ops.common.exception;

import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.i18n.MessageCatalog;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Signals a domain / business-rule violation (SKB §13.1–§13.2, §15.4).
 *
 * <p><strong>Add {@code BusinessRuleException}.</strong>
 *
 * <p>Thrown by services when an invariant, lifecycle transition, pricing rule, eligibility check, or
 * other business constraint fails. Localized API mapping is handled by {@link
 * BusinessRuleErrorLocalizer} / {@link GlobalExceptionHandler}.
 *
 * <p>The stable API code is always {@link ErrorCodes#BUSINESS_RULE_VIOLATION}; finer client copy uses
 * catalog message keys such as {@code business.state.invalid_transition}.
 *
 * <p>Do not use this for validation of request shape (use Bean Validation) or for authorization
 * (use access-denied / not-found-or-access-denied). Never put secrets, SQL, or stack traces in the
 * message exposed to clients.
 */
public class BusinessRuleException extends RuntimeException {

    private final String messageKey;
    private final BusinessRuleViolation violation;
    private final String field;

    private BusinessRuleException(
            BusinessRuleViolation violation, String messageKey, String detail, String field) {
        super(detail == null || detail.isBlank() ? defaultDetail(violation, messageKey) : detail);
        this.violation = violation;
        this.messageKey = normalizeMessageKey(messageKey);
        this.field = field;
    }

    /**
     * Generic business-rule violation (catalog key {@code error.business.rule_violation}).
     */
    public static BusinessRuleException generic() {
        return new BusinessRuleException(BusinessRuleViolation.RULE_VIOLATION, null, null, null);
    }

    /**
     * Known business-rule violation mapped to a catalog key.
     */
    public static BusinessRuleException of(BusinessRuleViolation violation) {
        Objects.requireNonNull(violation, "violation is required");
        return new BusinessRuleException(violation, null, null, null);
    }

    /**
     * Explicit catalog message key (e.g. {@code business.order.empty}).
     */
    public static BusinessRuleException forMessageKey(String messageKey) {
        Objects.requireNonNull(messageKey, "messageKey is required");
        return new BusinessRuleException(null, messageKey, null, null);
    }

    public static BusinessRuleException invalidTransition() {
        return of(BusinessRuleViolation.INVALID_TRANSITION);
    }

    public static BusinessRuleException alreadyActive() {
        return of(BusinessRuleViolation.ALREADY_ACTIVE);
    }

    public static BusinessRuleException alreadyInactive() {
        return of(BusinessRuleViolation.ALREADY_INACTIVE);
    }

    public static BusinessRuleException duplicateCode() {
        return of(BusinessRuleViolation.DUPLICATE_CODE);
    }

    public static BusinessRuleException duplicateCarrierCode() {
        return duplicate(BusinessRuleViolation.DUPLICATE_CODE, "code");
    }

    public static BusinessRuleException duplicateCarrierWhatsapp() {
        return duplicate(BusinessRuleViolation.DUPLICATE_CARRIER_WHATSAPP, "whatsappNumber");
    }

    public static BusinessRuleException duplicateCarrierEmployee() {
        return duplicate(BusinessRuleViolation.DUPLICATE_CARRIER_EMPLOYEE, "employeeId");
    }

    public static BusinessRuleException duplicateCarrierUser() {
        return duplicate(BusinessRuleViolation.DUPLICATE_CARRIER_USER, "userId");
    }

    public static BusinessRuleException duplicateEmail() {
        return duplicate(BusinessRuleViolation.DUPLICATE_EMAIL, "email");
    }

    public static BusinessRuleException duplicatePhone() {
        return duplicate(BusinessRuleViolation.DUPLICATE_PHONE, "phone");
    }

    public static BusinessRuleException duplicateUsername() {
        return duplicate(BusinessRuleViolation.DUPLICATE_USERNAME, "displayName");
    }

    public static BusinessRuleException clientTotalRejected() {
        return of(BusinessRuleViolation.CLIENT_TOTAL_REJECTED);
    }

    public static BusinessRuleException orderItemUnavailable() {
        return of(BusinessRuleViolation.ORDER_ITEM_UNAVAILABLE);
    }

    public static BusinessRuleException orderEmpty() {
        return of(BusinessRuleViolation.ORDER_EMPTY);
    }

    public static BusinessRuleException paymentNotVerified() {
        return of(BusinessRuleViolation.PAYMENT_NOT_VERIFIED);
    }

    public static BusinessRuleException customerRestricted() {
        return of(BusinessRuleViolation.CUSTOMER_RESTRICTED);
    }

    public static BusinessRuleException paymentAlreadyCaptured() {
        return of(BusinessRuleViolation.PAYMENT_ALREADY_CAPTURED);
    }

    public static BusinessRuleException refundNotAllowed() {
        return of(BusinessRuleViolation.REFUND_NOT_ALLOWED);
    }

    public Optional<BusinessRuleViolation> violation() {
        return Optional.ofNullable(violation);
    }

    public Optional<String> messageKey() {
        return Optional.ofNullable(messageKey);
    }

    public Optional<String> field() {
        return Optional.ofNullable(field);
    }

    private static BusinessRuleException duplicate(BusinessRuleViolation violation, String field) {
        return new BusinessRuleException(violation, null, null, field);
    }

    /**
     * Resolved catalog key for localization (violation key, explicit key, or generic business key).
     */
    public String resolvedMessageKey() {
        if (messageKey != null) {
            return messageKey;
        }
        if (violation != null) {
            return violation.messageKey();
        }
        return ErrorCodes.messageKey(ErrorCodes.BUSINESS_RULE_VIOLATION);
    }

    private static String defaultDetail(BusinessRuleViolation violation, String messageKey) {
        if (messageKey != null) {
            return messageKey;
        }
        if (violation != null) {
            return violation.messageKey();
        }
        return "business.rule_violation";
    }

    private static String normalizeMessageKey(String value) {
        if (value == null) {
            return null;
        }
        if (value.isBlank()) {
            throw new IllegalArgumentException("messageKey must not be blank");
        }
        String trimmed = value.trim();
        if (!trimmed.equals(trimmed.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException("messageKey must be lowercase");
        }
        String normalized = trimmed;
        if (!normalized.matches("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+")) {
            throw new IllegalArgumentException("messageKey must be a stable dot-separated catalog key");
        }
        return normalized;
    }

    /**
     * Known business-rule violations with catalog keys (SKB domain rules + pricing/order/payment).
     */
    public enum BusinessRuleViolation {
        RULE_VIOLATION(ErrorCodes.messageKey(ErrorCodes.BUSINESS_RULE_VIOLATION)),
        INVALID_TRANSITION(MessageCatalog.BUSINESS_STATE_INVALID_TRANSITION),
        ALREADY_ACTIVE("business.state.already_active"),
        ALREADY_INACTIVE("business.state.already_inactive"),
        DUPLICATE_CODE("business.duplicate.code"),
        DUPLICATE_CARRIER_WHATSAPP("business.duplicate.carrier_whatsapp"),
        DUPLICATE_CARRIER_EMPLOYEE("business.duplicate.carrier_employee"),
        DUPLICATE_CARRIER_USER("business.duplicate.carrier_user"),
        DUPLICATE_USERNAME("business.duplicate.username"),
        DUPLICATE_EMAIL("business.duplicate.email"),
        DUPLICATE_PHONE("business.duplicate.phone"),
        CLIENT_TOTAL_REJECTED(MessageCatalog.BUSINESS_PRICING_CLIENT_TOTAL_REJECTED),
        ORDER_ITEM_UNAVAILABLE("business.order.item_unavailable"),
        ORDER_EMPTY("business.order.empty"),
        PAYMENT_NOT_VERIFIED("business.payment.not_verified"),
        PAYMENT_ALREADY_CAPTURED("business.payment.already_captured"),
        REFUND_NOT_ALLOWED("business.refund.not_allowed"),
        CUSTOMER_RESTRICTED("business.customer.restricted");

        private final String messageKey;

        BusinessRuleViolation(String messageKey) {
            this.messageKey = messageKey;
        }

        public String messageKey() {
            return messageKey;
        }
    }
}
