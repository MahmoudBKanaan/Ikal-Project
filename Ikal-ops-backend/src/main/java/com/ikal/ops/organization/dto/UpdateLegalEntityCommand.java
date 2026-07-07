package com.ikal.ops.organization.dto;

import com.ikal.ops.organization.domain.LegalEntityStatus;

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
