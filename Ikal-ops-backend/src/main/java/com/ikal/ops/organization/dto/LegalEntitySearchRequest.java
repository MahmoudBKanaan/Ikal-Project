package com.ikal.ops.organization.dto;

import com.ikal.ops.organization.domain.LegalEntityStatus;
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
