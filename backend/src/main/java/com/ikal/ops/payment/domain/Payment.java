package com.ikal.ops.payment.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import com.ikal.ops.common.validation.CardSecurityCodeDetection;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import com.ikal.ops.common.validation.RawCardNumberDetection;
import com.ikal.ops.common.validation.SensitivePaymentDataDetection;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.Currency;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/** Server-owned payment metadata. Raw card data, CVV, credentials, and webhook payloads are forbidden. */
@Entity
@Table(name = "payments")
public class Payment extends IkalScopedEntity {
    @Column(name = "order_id", nullable = false, updatable = false)
    private UUID orderId;

    @Enumerated(EnumType.STRING)
    @Column(name = "method", nullable = false, updatable = false, length = 40)
    private PaymentMethod method;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 40)
    private PaymentStatus status;

    @Column(name = "amount", nullable = false, updatable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(name = "currency", nullable = false, updatable = false, length = 3)
    private String currency;

    @Column(name = "provider", updatable = false, length = 100)
    private String provider;

    @Column(name = "provider_payment_id", length = 255)
    private String providerPaymentId;

    @Column(name = "provider_reference", length = 255)
    private String providerReference;

    protected Payment() { }

    public Payment(UUID ikalCompanyId, UUID orderId, PaymentMethod method,
            BigDecimal amount, String currency, String provider,
            String providerPaymentId, String providerReference) {
        super(ikalCompanyId);
        this.orderId = Objects.requireNonNull(orderId, "orderId is required");
        this.method = Objects.requireNonNull(method, "method is required");
        this.amount = requireAmount(amount);
        this.currency = requireCurrency(currency);
        this.provider = optionalPlainText(provider, "provider", 100);
        this.providerPaymentId = optionalPlainText(
                providerPaymentId, "providerPaymentId", 255);
        this.providerReference = optionalPlainText(
                providerReference, "providerReference", 255);
        this.status = PaymentStatus.INITIATED;
    }

    public void markAuthorized() { transition(PaymentStatus.INITIATED, PaymentStatus.AUTHORIZED); }
    public void markCaptured() { transition(PaymentStatus.AUTHORIZED, PaymentStatus.CAPTURED); }

    public void markFailed() {
        requireOneOf(PaymentStatus.INITIATED, PaymentStatus.AUTHORIZED);
        status = PaymentStatus.FAILED;
    }

    public void cancel() {
        requireOneOf(PaymentStatus.INITIATED, PaymentStatus.AUTHORIZED);
        status = PaymentStatus.CANCELLED;
    }

    public void markPartiallyRefunded() {
        transition(PaymentStatus.CAPTURED, PaymentStatus.PARTIALLY_REFUNDED);
    }

    public void markRefunded() {
        requireOneOf(PaymentStatus.CAPTURED, PaymentStatus.PARTIALLY_REFUNDED);
        status = PaymentStatus.REFUNDED;
    }

    public void updateProviderReferences(String providerPaymentId, String providerReference) {
        requireOneOf(PaymentStatus.INITIATED, PaymentStatus.AUTHORIZED);
        String normalizedPaymentId = optionalPlainText(
                providerPaymentId, "providerPaymentId", 255);
        String normalizedReference = optionalPlainText(
                providerReference, "providerReference", 255);
        this.providerPaymentId = normalizedPaymentId;
        this.providerReference = normalizedReference;
    }

    public UUID getOrderId() { return orderId; }
    public PaymentMethod getMethod() { return method; }
    public PaymentStatus getStatus() { return status; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public String getProvider() { return provider; }
    public String getProviderPaymentId() { return providerPaymentId; }
    public String getProviderReference() { return providerReference; }

    private void transition(PaymentStatus expected, PaymentStatus target) {
        if (status != expected) {
            throw new IllegalStateException(
                    "payment must be " + expected + " but was " + status);
        }
        status = target;
    }

    private void requireOneOf(PaymentStatus first, PaymentStatus second) {
        if (status != first && status != second) {
            throw new IllegalStateException("payment cannot transition from " + status);
        }
    }

    private static BigDecimal requireAmount(BigDecimal value) {
        if (value == null || value.signum() <= 0 || value.scale() > 4
                || value.precision() > 19) {
            throw new IllegalArgumentException("amount is invalid");
        }
        return value;
    }

    private static String requireCurrency(String value) {
        if (value == null) throw new IllegalArgumentException("currency is required");
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        try {
            Currency.getInstance(normalized);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("currency is invalid");
        }
        return normalized;
    }

    private static String optionalPlainText(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) return null;
        String normalized = value.trim();
        if (normalized.codePointCount(0, normalized.length()) > maxLength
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
