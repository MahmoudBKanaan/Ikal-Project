package com.ikal.ops.file.service;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
@Component
public class HmacFileScannerWebhookSignatureVerifier implements FileScannerWebhookSignatureVerifier {
    private final String secret;
    public HmacFileScannerWebhookSignatureVerifier(@Value("${ikal.file.scanner.webhook-secret:}") String secret){this.secret=secret;}
    @Override public void verify(String signature,byte[] body) {
        if(secret==null||secret.length()<16) throw new IllegalStateException("file scanner webhook secret is not configured");
        if(signature==null||!signature.matches("(?i)(sha256=)?[0-9a-f]{64}"))
            throw new IllegalArgumentException("X-Scanner-Signature is invalid");
        try {
            Mac mac=Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8),"HmacSHA256"));
            byte[] supplied=HexFormat.of().parseHex(signature.replaceFirst("(?i)^sha256=", ""));
            if(!MessageDigest.isEqual(mac.doFinal(body),supplied))
                throw new IllegalArgumentException("file scanner signature is invalid");
        } catch(GeneralSecurityException exception){throw new IllegalStateException("HMAC-SHA256 is unavailable",exception);}
    }
}
