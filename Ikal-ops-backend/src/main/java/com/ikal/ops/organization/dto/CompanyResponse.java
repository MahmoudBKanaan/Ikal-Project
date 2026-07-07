package com.ikal.ops.organization.dto;

import com.ikal.ops.organization.domain.CompanyStatus;
import java.util.UUID;

public record CompanyResponse(
        UUID id,
        String nameEn,
        String nameAr,
        String code,
        String countryCode,
        String timezone,
        String defaultCurrency,
        CompanyStatus status
) {
}
