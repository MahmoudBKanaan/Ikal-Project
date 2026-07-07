package com.ikal.ops.organization.dto;

import java.util.UUID;

public record CreateLegalEntityCommand(
        UUID ikalCompanyId,
        UUID brandId,
        String legalNameEn,
        String legalNameAr,
        String commercialRegistrationNumber,
        String vatRegistrationNumber,
        String nationalAddress,
        String city,
        String countryCode
) {
}
