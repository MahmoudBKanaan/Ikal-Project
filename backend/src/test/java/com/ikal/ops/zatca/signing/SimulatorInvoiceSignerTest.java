package com.ikal.ops.zatca.signing;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class SimulatorInvoiceSignerTest {
    @Test
    void signsAndVerifiesWithoutExposingAPrivateKey() {
        SimulatorInvoiceSigner signer = new SimulatorInvoiceSigner();
        byte[] xml = "<Invoice/>".getBytes(StandardCharsets.UTF_8);
        InvoiceSignature signature = signer.sign(xml);
        assertThat(signature.credentialReference()).startsWith("secret-ref:");
        assertThat(signature.xmlSha256Hex()).hasSize(64);
        assertThat(signature.ecdsaSignatureBase64()).isNotBlank();
        assertThat(signer.verify(xml, signature)).isTrue();
        assertThat(signer.verify("<other/>".getBytes(StandardCharsets.UTF_8), signature)).isFalse();
        assertThat(signature.toString()).doesNotContain("BEGIN PRIVATE KEY");
    }
}
