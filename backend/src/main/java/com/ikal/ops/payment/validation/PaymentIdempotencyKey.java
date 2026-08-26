package com.ikal.ops.payment.validation;

public final class PaymentIdempotencyKey {
    private PaymentIdempotencyKey() { }

    public static String requireValid(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Idempotency-Key is required");
        }
        String normalized = value.trim();
        if (normalized.length() > 255
                || !normalized.matches("[A-Za-z0-9][A-Za-z0-9._:-]*")) {
            throw new IllegalArgumentException("Idempotency-Key is invalid");
        }
        return normalized;
    }
}
