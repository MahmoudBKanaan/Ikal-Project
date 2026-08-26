package com.ikal.ops.outlet.dto;

import com.ikal.ops.outlet.domain.OutletStatus;
import com.ikal.ops.outlet.domain.OutletType;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;
import org.springframework.util.StringUtils;

public record OutletSearchRequest(
        @NotNull UUID ikalCompanyId,
        UUID brandId,
        UUID legalEntityId,
        OutletType outletType,
        OutletStatus status,
        String city,
        String query
) {

    public OutletSearchRequest {
        city = StringUtils.hasText(city) ? city.trim() : null;
        query = StringUtils.hasText(query) ? query.trim() : null;
    }

    public OutletSearchQuery toQuery() {
        return new OutletSearchQuery(ikalCompanyId, brandId, legalEntityId, outletType, status, city, query);
    }
}
