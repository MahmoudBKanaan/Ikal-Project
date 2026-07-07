package com.ikal.ops.organization.dto;

import com.ikal.ops.organization.domain.LegalEntity;
import com.ikal.ops.organization.domain.LegalEntityStatus;
import java.util.UUID;

public record LegalEntityResponse(
        UUID id,
        UUID ikalCompanyId,
        UUID brandId,
        String legalNameEn,
        String legalNameAr,
        String commercialRegistrationNumber,
        String vatRegistrationNumber,
        String nationalAddress,
        String city,
        String countryCode,
        LegalEntityStatus status
) {

    public static LegalEntityResponse from(LegalEntity legalEntity) {
        return new LegalEntityResponse(
                legalEntity.getId(),
                legalEntity.getIkalCompanyId(),
                legalEntity.getBrandId(),
                legalEntity.getLegalNameEn(),
                legalEntity.getLegalNameAr(),
                legalEntity.getCommercialRegistrationNumber(),
                legalEntity.getVatRegistrationNumber(),
                legalEntity.getNationalAddress(),
                legalEntity.getCity(),
                legalEntity.getCountryCode(),
                legalEntity.getStatus());
    }
}
