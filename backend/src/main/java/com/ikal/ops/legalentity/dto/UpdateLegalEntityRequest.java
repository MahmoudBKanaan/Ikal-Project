package com.ikal.ops.legalentity.dto;

import com.ikal.ops.legalentity.domain.LegalEntityStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.util.UUID;

public record UpdateLegalEntityRequest(
        @NotBlank String legalNameEn,
        @NotBlank String legalNameAr,
        String vatRegistrationNumber,
        String nationalAddress,
        String city,
        UUID cityId,
        UUID neighborhoodId,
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
                cityId,
                neighborhoodId,
                countryCode,
                status,
                statusReason);
    }

    public UpdateLegalEntityRequest(
            String legalNameEn, String legalNameAr, String vatRegistrationNumber,
            String nationalAddress, String city, String countryCode,
            LegalEntityStatus status, String statusReason) {
        this(legalNameEn, legalNameAr, vatRegistrationNumber, nationalAddress,
                city, null, null, countryCode, status, statusReason);
    }
}
