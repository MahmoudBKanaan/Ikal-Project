package com.ikal.ops.payment.integration;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Objects;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public class HmacSha256PaymentWebhookSignatureVerifier
        implements PaymentWebhookSignatureVerifier {
    private static final String ALGORITHM = "HmacSHA256";
    private final PaymentWebhookSigningSecretResolver secretResolver;

    public HmacSha256PaymentWebhookSignatureVerifier(
            PaymentWebhookSigningSecretResolver secretResolver) {
        this.secretResolver = Objects.requireNonNull(secretResolver, "secretResolver is required");
    }

    @Override
    public void verify(String providerCode, ProviderWebhookRequest request,
            String signatureHeaderValue) {
        String provider = requireProviderCode(providerCode);
        Objects.requireNonNull(request, "request is required");
        byte[] suppliedSignature = parseSignature(signatureHeaderValue);
        byte[] secret = secretResolver.resolveSigningSecret(provider);
        if (secret == null) {
            throw new SecurityException("webhook signing secret is unavailable");
        }
        if (secret.length < 32) {
            Arrays.fill(secret, (byte) 0);
            throw new SecurityException("webhook signing secret is invalid");
        }
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(secret, ALGORITHM));
            byte[] expectedSignature = mac.doFinal(request.body());
            boolean valid = MessageDigest.isEqual(expectedSignature, suppliedSignature);
            Arrays.fill(expectedSignature, (byte) 0);
            if (!valid) throw new SecurityException("invalid webhook signature");
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("webhook signature verification is unavailable", exception);
        } finally {
            Arrays.fill(secret, (byte) 0);
            Arrays.fill(suppliedSignature, (byte) 0);
        }
    }

    private static byte[] parseSignature(String value) {
        if (value == null || value.isBlank()) {
            throw new SecurityException("webhook signature is required");
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (normalized.startsWith("sha256=")) normalized = normalized.substring(7);
        if (!normalized.matches("[0-9a-f]{64}")) {
            throw new SecurityException("webhook signature is invalid");
        }
        return HexFormat.of().parseHex(normalized);
    }

    private static String requireProviderCode(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("providerCode is required");
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!normalized.matches("[A-Z][A-Z0-9_]{1,49}")) {
            throw new IllegalArgumentException("providerCode is invalid");
        }
        return normalized;
    }
}
