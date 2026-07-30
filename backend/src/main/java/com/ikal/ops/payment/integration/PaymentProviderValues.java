package com.ikal.ops.payment.integration;

import com.ikal.ops.common.validation.CardSecurityCodeDetection;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import com.ikal.ops.common.validation.RawCardNumberDetection;
import com.ikal.ops.common.validation.SensitivePaymentDataDetection;
import java.math.BigDecimal;
import java.util.Currency;
import java.util.Locale;

final class PaymentProviderValues {
    private PaymentProviderValues() { }

    static BigDecimal requireMoney(BigDecimal value, String field) {
        if (value == null || value.signum() <= 0 || value.scale() > 4
                || value.precision() > 19) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return value;
    }

    static String requireCurrency(String value) {
        if (value == null) throw new IllegalArgumentException("currency is required");
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        try {
            Currency.getInstance(normalized);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("currency is invalid");
        }
        return normalized;
    }

    static String requireText(String value, String field, int maxLength) {
        String normalized = optionalText(value, field, maxLength);
        if (normalized == null) throw new IllegalArgumentException(field + " is required");
        return normalized;
    }

    static String optionalText(String value, String field, int maxLength) {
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
