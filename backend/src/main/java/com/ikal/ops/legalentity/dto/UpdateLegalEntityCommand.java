package com.ikal.ops.legalentity.dto;

import com.ikal.ops.legalentity.domain.LegalEntityStatus;
import java.util.UUID;

public record UpdateLegalEntityCommand(
        String legalNameEn,
        String legalNameAr,
        String vatRegistrationNumber,
        String nationalAddress,
        String city,
        UUID cityId,
        UUID neighborhoodId,
        String countryCode,
        LegalEntityStatus status,
        String statusReason
) {
    public UpdateLegalEntityCommand(
            String legalNameEn, String legalNameAr, String vatRegistrationNumber,
            String nationalAddress, String city, String countryCode,
            LegalEntityStatus status, String statusReason) {
        this(legalNameEn, legalNameAr, vatRegistrationNumber, nationalAddress,
                city, null, null, countryCode, status, statusReason);
    }
}
