package com.ikal.ops.payment.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import java.math.BigDecimal;

public record RefundPaymentRequest(String amount, String reason) {
    public RefundPaymentRequest {
        if (amount == null || amount.isBlank()) {
            throw new IllegalArgumentException("refund amount is required");
        }
        BigDecimal parsed;
        try {
            parsed = new BigDecimal(amount.trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("refund amount is invalid", exception);
        }
        if (parsed.signum() <= 0 || parsed.scale() > 4 || parsed.precision() > 19) {
            throw new IllegalArgumentException("refund amount is invalid");
        }
        amount = parsed.toPlainString();
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("refund reason is required");
        }
        reason = reason.trim();
        if (reason.codePointCount(0, reason.length()) > 1000
                || reason.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(reason)) {
            throw new IllegalArgumentException("refund reason is invalid");
        }
    }

    public BigDecimal decimalAmount() {
        return new BigDecimal(amount);
    }

    @JsonAnySetter
    public void rejectClientOwnedField(String fieldName, Object ignoredValue) {
        throw new IllegalArgumentException("client payment field is not accepted: " + fieldName);
    }
}
