package com.ikal.ops.legalentity.dto;

import com.ikal.ops.legalentity.domain.CertificateType;
import com.ikal.ops.legalentity.domain.LegalEntityCertificate;
import com.ikal.ops.legalentity.domain.LegalEntityCertificateStatus;
import java.time.LocalDate;
import java.util.UUID;

public record LegalEntityCertificateResponse(
        UUID id,
        UUID legalEntityId,
        CertificateType type,
        LocalDate issuedAt,
        LocalDate expiresAt,
        LegalEntityCertificateStatus status
) {

    public static LegalEntityCertificateResponse from(LegalEntityCertificate certificate) {
        return new LegalEntityCertificateResponse(
                certificate.getId(),
                certificate.getLegalEntityId(),
                certificate.getType(),
                certificate.getIssuedAt(),
                certificate.getExpiresAt(),
                certificate.getStatus());
    }
}
