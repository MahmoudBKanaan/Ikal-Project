package com.ikal.ops.legalentity.dto;

import com.ikal.ops.legalentity.domain.LegalEntityStatus;
import java.util.UUID;

public record LegalEntitySearchQuery(
        UUID ikalCompanyId,
        UUID brandId,
        LegalEntityStatus status,
        String query
) {
}
