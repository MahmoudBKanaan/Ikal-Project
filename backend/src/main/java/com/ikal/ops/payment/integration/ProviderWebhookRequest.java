package com.ikal.ops.payment.integration;

import java.util.Arrays;
import java.util.Map;
import java.util.Objects;

/** Transient webhook transport data. It must be verified and must never be persisted. */
public final class ProviderWebhookRequest {
    private final byte[] body;
    private final Map<String, String> headers;

    public ProviderWebhookRequest(byte[] body, Map<String, String> headers) {
        this.body = Arrays.copyOf(Objects.requireNonNull(body, "body is required"), body.length);
        this.headers = Map.copyOf(Objects.requireNonNull(headers, "headers are required"));
    }

    public byte[] body() { return Arrays.copyOf(body, body.length); }
    public Map<String, String> headers() { return headers; }

    @Override
    public String toString() {
        return "ProviderWebhookRequest[body=[REDACTED], headers=[REDACTED]]";
    }
}
