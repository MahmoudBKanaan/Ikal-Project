package com.ikal.ops.zatca.signing;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.spec.ECGenParameterSpec;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.stereotype.Component;

/**
 * In-memory ECDSA P-256 signer for the development simulator.
 *
 * <p>The private key exists only in process memory and is referenced as
 * {@code secret-ref:dev/zatca-simulator/ephemeral-p256}. It is never written to the
 * database, logs, or API responses. This is not a production signature.
 */
@Component
public class SimulatorInvoiceSigner implements InvoiceSigner {
    public static final String CREDENTIAL_REFERENCE = "secret-ref:dev/zatca-simulator/ephemeral-p256";

    private final KeyPair keyPair;

    public SimulatorInvoiceSigner() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
            generator.initialize(new ECGenParameterSpec("secp256r1"), new SecureRandom());
            this.keyPair = generator.generateKeyPair();
        } catch (Exception exception) {
            throw new IllegalStateException("simulator signing key could not be created", exception);
        }
    }

    @Override
    public InvoiceSignature sign(byte[] canonicalXml) {
        byte[] digest = sha256(canonicalXml);
        try {
            Signature signature = Signature.getInstance("SHA256withECDSA");
            signature.initSign(keyPair.getPrivate());
            signature.update(digest);
            byte[] signed = signature.sign();
            return new InvoiceSignature(
                    HexFormat.of().formatHex(digest),
                    Base64.getEncoder().encodeToString(signed),
                    Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded()),
                    null,
                    CREDENTIAL_REFERENCE);
        } catch (Exception exception) {
            throw new IllegalStateException("simulator invoice signing failed", exception);
        }
    }

    @Override
    public boolean verify(byte[] canonicalXml, InvoiceSignature signature) {
        if (signature == null || signature.ecdsaSignatureBase64() == null) {
            return false;
        }
        try {
            Signature verifier = Signature.getInstance("SHA256withECDSA");
            verifier.initVerify(keyPair.getPublic());
            verifier.update(sha256(canonicalXml));
            return verifier.verify(Base64.getDecoder().decode(signature.ecdsaSignatureBase64()));
        } catch (Exception exception) {
            return false;
        }
    }

    public static byte[] sha256(byte[] content) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(content);
        } catch (Exception exception) {
            throw new IllegalStateException("SHA-256 is required", exception);
        }
    }

    public static String sha256Hex(byte[] content) {
        return HexFormat.of().formatHex(sha256(content));
    }

    public static String sha256Hex(String utf8) {
        return sha256Hex(utf8.getBytes(StandardCharsets.UTF_8));
    }
}
