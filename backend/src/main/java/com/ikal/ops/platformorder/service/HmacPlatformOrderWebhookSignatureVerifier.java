package com.ikal.ops.platformorder.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/** Provider-specific HMAC-SHA256 verification. Secrets remain deployment configuration. */
@Component
public class HmacPlatformOrderWebhookSignatureVerifier
        implements PlatformOrderWebhookSignatureVerifier {
    private final Environment environment;

    public HmacPlatformOrderWebhookSignatureVerifier(Environment environment) {
        this.environment = environment;
    }

    @Override public void verify(String provider, String suppliedSignature, byte[] body) {
        String secret = environment.getProperty(
                "ikal.platform-orders.webhook-secrets." + provider.toLowerCase());
        if (secret == null || secret.length() < 16) {
            throw new IllegalStateException("platform order webhook secret is not configured");
        }
        if (suppliedSignature == null || !suppliedSignature.matches("(?i)(sha256=)?[0-9a-f]{64}")) {
            throw new IllegalArgumentException("X-Platform-Signature is invalid");
        }
        String supplied = suppliedSignature.replaceFirst("(?i)^sha256=", "").toLowerCase();
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] expected = mac.doFinal(body);
            if (!MessageDigest.isEqual(expected, HexFormat.of().parseHex(supplied))) {
                throw new IllegalArgumentException("platform order webhook signature is invalid");
            }
        } catch (java.security.GeneralSecurityException exception) {
            throw new IllegalStateException("HMAC-SHA256 is unavailable", exception);
        }
    }
}
