package com.ikal.ops.legalentity.dto;

import com.ikal.ops.legalentity.domain.CertificateType;
import java.time.LocalDate;

public record AddCertificateCommand(
        CertificateType type,
        String fileSecretRef,
        LocalDate issuedAt,
        LocalDate expiresAt
) {
    @Override
    public String toString() {
        return "AddCertificateCommand[type=" + type
                + ", fileSecretRef=[REDACTED], issuedAt=" + issuedAt
                + ", expiresAt=" + expiresAt + "]";
    }
}
