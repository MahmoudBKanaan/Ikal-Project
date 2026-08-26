package com.ikal.ops.legalentity.dto;

import java.util.UUID;

/**
 * Service command to create a legal entity.
 *
 * <p><strong>Ensure {@code legal_entities} has no mandatory brand relationship.</strong> {@code
 * brandId} is optional (SKB §1.3 / §18.2).
 */
public record CreateLegalEntityCommand(
        UUID ikalCompanyId,
        UUID brandId,
        String legalNameEn,
        String legalNameAr,
        String commercialRegistrationNumber,
        String vatRegistrationNumber,
        String nationalAddress,
        String city,
        UUID cityId,
        UUID neighborhoodId,
        String countryCode
) {
    public CreateLegalEntityCommand(
            UUID ikalCompanyId, UUID brandId, String legalNameEn, String legalNameAr,
            String commercialRegistrationNumber, String vatRegistrationNumber,
            String nationalAddress, String city, String countryCode) {
        this(ikalCompanyId, brandId, legalNameEn, legalNameAr,
                commercialRegistrationNumber, vatRegistrationNumber, nationalAddress,
                city, null, null, countryCode);
    }
}
