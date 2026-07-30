package com.ikal.ops.outlet.dto;

import com.ikal.ops.outlet.domain.OutletStatus;
import com.ikal.ops.outlet.domain.OutletType;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;
import org.springframework.util.StringUtils;

public record OutletSearchRequest(
        @NotNull UUID ikalCompanyId,
        UUID brandId,
        OutletType outletType,
        OutletStatus status,
        String query
) {

    public OutletSearchRequest {
        query = StringUtils.hasText(query) ? query.trim() : null;
    }

    public OutletSearchQuery toQuery() {
        return new OutletSearchQuery(ikalCompanyId, brandId, outletType, status, query);
    }
}
