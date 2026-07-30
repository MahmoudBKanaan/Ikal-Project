package com.ikal.ops.brand.dto;

import com.ikal.ops.brand.domain.BrandPositioning;
import com.ikal.ops.brand.domain.BrandStatus;
import com.ikal.ops.brand.domain.BrandType;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;
import org.springframework.util.StringUtils;

/**
 * Brand search request.
 *
 * <p><strong>Ensure one legal entity can own multiple brands.</strong> Optional {@code
 * legalEntityId} lists all brands for that LE without assuming a single row.
 */
public record BrandSearchRequest(
        @NotNull UUID ikalCompanyId,
        UUID legalEntityId,
        BrandType brandType,
        BrandPositioning positioning,
        BrandStatus status,
        String query
) {

    public BrandSearchRequest {
        query = StringUtils.hasText(query) ? query.trim() : null;
    }

    public BrandSearchQuery toQuery() {
        return new BrandSearchQuery(ikalCompanyId, legalEntityId, brandType, positioning, status, query);
    }
}
