package com.ikal.ops.legalentity.dto;

import com.ikal.ops.legalentity.domain.LegalEntityStatus;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;
import org.springframework.util.StringUtils;

public record LegalEntitySearchRequest(
        @NotNull UUID ikalCompanyId,
        UUID brandId,
        LegalEntityStatus status,
        String query
) {

    public LegalEntitySearchRequest {
        query = StringUtils.hasText(query) ? query.trim() : null;
    }

    public LegalEntitySearchQuery toQuery() {
        return new LegalEntitySearchQuery(ikalCompanyId, brandId, status, query);
    }
}
