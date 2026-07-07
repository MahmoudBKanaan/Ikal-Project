package com.ikal.ops.organization.dto;

import com.ikal.ops.organization.domain.CertificateType;
import java.time.LocalDate;

public record AddCertificateCommand(
        CertificateType type,
        String fileSecretRef,
        LocalDate issuedAt,
        LocalDate expiresAt
) {
}
