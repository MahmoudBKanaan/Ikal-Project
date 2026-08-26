package com.ikal.ops.legalentity.dto;

import com.ikal.ops.common.validation.NoControlCharacters;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.UUID;

/**
 * Create legal entity request (SKB §18.2).
 *
 * <p><strong>Ensure {@code legal_entities} has no mandatory brand relationship.</strong> {@code
 * brandId} is optional (legacy reverse link). Prefer ownership via {@code brands.legal_entity_id}.
 */
public record CreateLegalEntityRequest(
        @NotNull UUID ikalCompanyId,
        /** Optional; null is valid — legal_entities has no mandatory brand relationship. */
        UUID brandId,
        @NotBlank @NoControlCharacters String legalNameEn,
        @NotBlank @NoControlCharacters String legalNameAr,
        @NoControlCharacters String commercialRegistrationNumber,
        @NoControlCharacters String vatRegistrationNumber,
        @NoControlCharacters String nationalAddress,
        @NoControlCharacters String city,
        UUID cityId,
        UUID neighborhoodId,
        @Pattern(regexp = "^[A-Za-z]{2}$", message = "countryCode must be a 2-letter ISO code")
        @NoControlCharacters String countryCode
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
                cityId,
                neighborhoodId,
                countryCode);
    }

    public CreateLegalEntityRequest(
            UUID ikalCompanyId, UUID brandId, String legalNameEn, String legalNameAr,
            String commercialRegistrationNumber, String vatRegistrationNumber,
            String nationalAddress, String city, String countryCode) {
        this(ikalCompanyId, brandId, legalNameEn, legalNameAr,
                commercialRegistrationNumber, vatRegistrationNumber, nationalAddress,
                city, null, null, countryCode);
    }
}
