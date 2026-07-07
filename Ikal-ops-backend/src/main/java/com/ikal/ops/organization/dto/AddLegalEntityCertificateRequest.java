package com.ikal.ops.organization.dto;

import com.ikal.ops.organization.domain.CertificateType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record AddLegalEntityCertificateRequest(
        @NotNull CertificateType type,
        @NotBlank String fileSecretRef,
        @NotNull LocalDate issuedAt,
        @NotNull LocalDate expiresAt
) {

    public AddLegalEntityCertificateRequest {
        if (issuedAt != null && expiresAt != null && expiresAt.isBefore(issuedAt)) {
            throw new IllegalArgumentException("expiresAt must be on or after issuedAt");
        }
    }

    public AddCertificateCommand toCommand() {
        return new AddCertificateCommand(type, fileSecretRef, issuedAt, expiresAt);
    }
}
