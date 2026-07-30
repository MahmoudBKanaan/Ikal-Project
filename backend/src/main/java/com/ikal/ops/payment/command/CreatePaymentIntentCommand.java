package com.ikal.ops.payment.command;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.ikal.ops.payment.domain.PaymentMethod;
import java.net.URI;
import java.util.Objects;
import java.util.UUID;

/** Client-selectable routing only; amount, currency, status, and provider IDs are server-owned. */
public record CreatePaymentIntentCommand(
        UUID orderId, PaymentMethod method, String providerCode, URI returnUrl) {
    public CreatePaymentIntentCommand {
        Objects.requireNonNull(orderId, "orderId is required");
        Objects.requireNonNull(method, "method is required");
        if (providerCode == null || providerCode.isBlank()) {
            throw new IllegalArgumentException("providerCode is required");
        }
        providerCode = providerCode.trim();
        Objects.requireNonNull(returnUrl, "returnUrl is required");
    }

    /**
     * Fail closed even when the application ObjectMapper is configured to ignore unknown fields.
     * In particular, clients cannot smuggle status, paymentStatus, or paid into this command.
     */
    @JsonAnySetter
    public void rejectClientOwnedField(String fieldName, Object ignoredValue) {
        throw new IllegalArgumentException(
                "client payment field is not accepted: " + fieldName);
    }
}
