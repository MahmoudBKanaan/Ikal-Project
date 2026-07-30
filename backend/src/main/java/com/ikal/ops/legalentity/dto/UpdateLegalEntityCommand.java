package com.ikal.ops.legalentity.dto;

import com.ikal.ops.legalentity.domain.LegalEntityStatus;

public record UpdateLegalEntityCommand(
        String legalNameEn,
        String legalNameAr,
        String vatRegistrationNumber,
        String nationalAddress,
        String city,
        String countryCode,
        LegalEntityStatus status,
        String statusReason
) {
}
