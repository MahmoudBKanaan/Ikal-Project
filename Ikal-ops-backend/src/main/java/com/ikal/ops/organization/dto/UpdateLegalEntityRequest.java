package com.ikal.ops.organization.dto;

import com.ikal.ops.organization.domain.LegalEntityStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record UpdateLegalEntityRequest(
        @NotBlank String legalNameEn,
        @NotBlank String legalNameAr,
        String vatRegistrationNumber,
        String nationalAddress,
        String city,
        @Pattern(regexp = "^[A-Za-z]{2}$", message = "countryCode must be a 2-letter ISO code")
        String countryCode,
        LegalEntityStatus status,
        String statusReason
) {

    public UpdateLegalEntityCommand toCommand() {
        return new UpdateLegalEntityCommand(
                legalNameEn,
                legalNameAr,
                vatRegistrationNumber,
                nationalAddress,
                city,
                countryCode,
                status,
                statusReason);
    }
}
