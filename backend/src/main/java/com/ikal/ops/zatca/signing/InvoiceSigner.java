package com.ikal.ops.zatca.signing;

/** Signs a canonical invoice XML hash. Production implementations must use an HSM/keystore. */
public interface InvoiceSigner {
    InvoiceSignature sign(byte[] canonicalXml);

    boolean verify(byte[] canonicalXml, InvoiceSignature signature);
}
