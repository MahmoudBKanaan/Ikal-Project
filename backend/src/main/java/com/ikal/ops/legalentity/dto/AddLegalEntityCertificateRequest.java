package com.ikal.ops.legalentity.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.ikal.ops.legalentity.domain.CertificateType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record AddLegalEntityCertificateRequest(
        @NotNull CertificateType type,
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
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

    @Override
    public String toString() {
        return "AddLegalEntityCertificateRequest[type=" + type
                + ", fileSecretRef=[REDACTED], issuedAt=" + issuedAt
                + ", expiresAt=" + expiresAt + "]";
    }
}
