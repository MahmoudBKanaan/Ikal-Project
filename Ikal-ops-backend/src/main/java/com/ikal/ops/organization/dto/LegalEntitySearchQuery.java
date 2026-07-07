package com.ikal.ops.organization.dto;

import com.ikal.ops.organization.domain.LegalEntityStatus;
import java.util.UUID;

public record LegalEntitySearchQuery(
        UUID ikalCompanyId,
        UUID brandId,
        LegalEntityStatus status,
        String query
) {
}
