package com.ikal.ops.outlet.dto;

import com.ikal.ops.outlet.domain.OutletStatus;
import com.ikal.ops.outlet.domain.OutletType;
import java.util.UUID;

public record OutletSearchQuery(
        UUID ikalCompanyId,
        UUID brandId,
        OutletType outletType,
        OutletStatus status,
        String query
) {
}
