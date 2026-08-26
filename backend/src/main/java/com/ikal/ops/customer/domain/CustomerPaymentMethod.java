package com.ikal.ops.customer.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import com.ikal.ops.common.validation.CardSecurityCodeDetection;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import com.ikal.ops.common.validation.RawCardNumberDetection;
import com.ikal.ops.common.validation.SensitivePaymentDataDetection;
import com.ikal.ops.payment.domain.PaymentMethod;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A customer-owned reference to a payment method tokenized by an external provider. */
@Entity
@Table(name = "customer_payment_methods")
public class CustomerPaymentMethod extends IkalScopedEntity {
    @Column(name = "customer_id", nullable = false, updatable = false)
    private UUID customerId;

    @Column(name = "provider", nullable = false, updatable = false, length = 100)
    private String provider;

    @Column(name = "provider_payment_method_id", nullable = false, updatable = false, length = 255)
    private String providerPaymentMethodId;

    @Enumerated(EnumType.STRING)
    @Column(name = "method", nullable = false, updatable = false, length = 40)
    private PaymentMethod method;

    @Enumerated(EnumType.STRING)
    @Column(name = "card_brand", nullable = false, updatable = false, length = 40)
    private CustomerPaymentCardBrand cardBrand;

    @Column(name = "last_four", nullable = false, updatable = false, length = 4)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String lastFour;

    @Column(name = "expiry_month", updatable = false)
    @JdbcTypeCode(SqlTypes.SMALLINT)
    private Integer expiryMonth;

    @Column(name = "expiry_year", updatable = false)
    @JdbcTypeCode(SqlTypes.SMALLINT)
    private Integer expiryYear;

    @Column(name = "default_method", nullable = false)
    private boolean defaultMethod;

    protected CustomerPaymentMethod() { }

    public CustomerPaymentMethod(UUID ikalCompanyId, UUID customerId, String provider,
            String providerPaymentMethodId, PaymentMethod method,
            CustomerPaymentCardBrand cardBrand, String lastFour,
            Integer expiryMonth, Integer expiryYear, boolean defaultMethod) {
        super(ikalCompanyId);
        this.customerId = Objects.requireNonNull(customerId, "customerId is required");
        this.provider = requireSafeReference(provider, "provider", 100).toUpperCase(Locale.ROOT);
        this.providerPaymentMethodId = requireSafeReference(
                providerPaymentMethodId, "providerPaymentMethodId", 255);
        this.method = requireSupportedMethod(method);
        this.cardBrand = Objects.requireNonNull(cardBrand, "cardBrand is required");
        this.lastFour = requireLastFour(lastFour);
        requireExpiry(expiryMonth, expiryYear);
        this.expiryMonth = expiryMonth;
        this.expiryYear = expiryYear;
        this.defaultMethod = defaultMethod;
    }

    public void makeDefault() { defaultMethod = true; }
    public void clearDefault() { defaultMethod = false; }
    public boolean belongsToCustomer(UUID id) { return customerId.equals(id); }

    public UUID getCustomerId() { return customerId; }
    public String getProvider() { return provider; }
    public String getProviderPaymentMethodId() { return providerPaymentMethodId; }
    public PaymentMethod getMethod() { return method; }
    public CustomerPaymentCardBrand getCardBrand() { return cardBrand; }
    public String getLastFour() { return lastFour; }
    public Integer getExpiryMonth() { return expiryMonth; }
    public Integer getExpiryYear() { return expiryYear; }
    public boolean isDefaultMethod() { return defaultMethod; }

    private static PaymentMethod requireSupportedMethod(PaymentMethod value) {
        if (value != PaymentMethod.CARD && value != PaymentMethod.MADA) {
            throw new IllegalArgumentException("method must be CARD or MADA");
        }
        return value;
    }

    private static String requireLastFour(String value) {
        if (value == null || !value.matches("[0-9]{4}")) {
            throw new IllegalArgumentException("lastFour must contain exactly four digits");
        }
        return value;
    }

    private static void requireExpiry(Integer month, Integer year) {
        if ((month == null) != (year == null)
                || (month != null && (month < 1 || month > 12 || year < 2020 || year > 2200))) {
            throw new IllegalArgumentException("expiry is invalid");
        }
    }

    private static String requireSafeReference(String value, String field, int maximumLength) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required");
        String normalized = value.trim();
        if (normalized.codePointCount(0, normalized.length()) > maximumLength
                || normalized.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(normalized)
                || CardSecurityCodeDetection.containsCardSecurityCode(normalized)
                || SensitivePaymentDataDetection.containsSensitivePaymentData(normalized)
                || RawCardNumberDetection.containsRawCardNumber(normalized)) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return normalized;
    }
}
