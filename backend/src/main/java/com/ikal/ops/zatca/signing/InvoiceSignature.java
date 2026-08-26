package com.ikal.ops.zatca.signing;

/** Cryptographic material produced by {@link InvoiceSigner}. Private keys are never included. */
public record InvoiceSignature(
        String xmlSha256Hex,
        String ecdsaSignatureBase64,
        String ecdsaPublicKeyBase64,
        String certificateSignatureBase64,
        String credentialReference) {
}
