package com.ikal.ops.organization.dto;

import com.ikal.ops.organization.domain.CertificateType;
import com.ikal.ops.organization.domain.LegalEntityCertificate;
import com.ikal.ops.organization.domain.LegalEntityCertificateStatus;
import java.time.LocalDate;
import java.util.UUID;

public record LegalEntityCertificateResponse(
        UUID id,
        UUID legalEntityId,
        CertificateType type,
        String fileSecretRef,
        LocalDate issuedAt,
        LocalDate expiresAt,
        LegalEntityCertificateStatus status
) {

    public static LegalEntityCertificateResponse from(LegalEntityCertificate certificate) {
        return new LegalEntityCertificateResponse(
                certificate.getId(),
                certificate.getLegalEntityId(),
                certificate.getType(),
                certificate.getFileSecretRef(),
                certificate.getIssuedAt(),
                certificate.getExpiresAt(),
                certificate.getStatus());
    }
}
