package com.ikal.ops.organization.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.UUID;

public record CreateLegalEntityRequest(
        @NotNull UUID ikalCompanyId,
        @NotNull UUID brandId,
        @NotBlank String legalNameEn,
        @NotBlank String legalNameAr,
        @NotBlank String commercialRegistrationNumber,
        String vatRegistrationNumber,
        String nationalAddress,
        String city,
        @Pattern(regexp = "^[A-Za-z]{2}$", message = "countryCode must be a 2-letter ISO code")
        String countryCode
) {

    public CreateLegalEntityCommand toCommand() {
        return new CreateLegalEntityCommand(
                ikalCompanyId,
                brandId,
                legalNameEn,
                legalNameAr,
                commercialRegistrationNumber,
                vatRegistrationNumber,
                nationalAddress,
                city,
                countryCode);
    }
}
