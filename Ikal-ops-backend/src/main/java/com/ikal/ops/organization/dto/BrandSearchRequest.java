package com.ikal.ops.organization.dto;

import com.ikal.ops.organization.domain.BrandPositioning;
import com.ikal.ops.organization.domain.BrandStatus;
import com.ikal.ops.organization.domain.BrandType;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;
import org.springframework.util.StringUtils;

public record BrandSearchRequest(
        @NotNull UUID ikalCompanyId,
        BrandType brandType,
        BrandPositioning positioning,
        BrandStatus status,
        String query
) {

    public BrandSearchRequest {
        query = StringUtils.hasText(query) ? query.trim() : null;
    }

    public BrandSearchQuery toQuery() {
        return new BrandSearchQuery(ikalCompanyId, brandType, positioning, status, query);
    }
}
