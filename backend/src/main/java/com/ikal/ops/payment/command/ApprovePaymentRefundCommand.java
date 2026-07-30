package com.ikal.ops.payment.command;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

public record ApprovePaymentRefundCommand(
        UUID paymentId, BigDecimal amount, String reason, String idempotencyKey) {
    public ApprovePaymentRefundCommand {
        Objects.requireNonNull(paymentId, "paymentId is required");
        if (amount == null || amount.signum() <= 0 || amount.scale() > 4
                || amount.precision() > 19) {
            throw new IllegalArgumentException("refund amount is invalid");
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("refund reason is required");
        }
        reason = reason.trim();
        if (reason.codePointCount(0, reason.length()) > 1000
                || reason.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(reason)) {
            throw new IllegalArgumentException("refund reason is invalid");
        }
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException("idempotencyKey is required");
        }
        idempotencyKey = idempotencyKey.trim();
        if (idempotencyKey.length() > 255
                || !idempotencyKey.matches("[A-Za-z0-9][A-Za-z0-9._:-]*")) {
            throw new IllegalArgumentException("idempotencyKey is invalid");
        }
    }

    /** Rejects client attempts to append status or other server-owned payment fields. */
    @JsonAnySetter
    public void rejectClientOwnedField(String fieldName, Object ignoredValue) {
        throw new IllegalArgumentException(
                "client payment field is not accepted: " + fieldName);
    }
}
