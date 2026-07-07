package com.ikal.ops.organization.dto;

import com.ikal.ops.organization.domain.BrandPositioning;
import com.ikal.ops.organization.domain.BrandStatus;
import com.ikal.ops.organization.domain.BrandType;
import java.util.UUID;

public record BrandSearchQuery(
        UUID ikalCompanyId,
        BrandType brandType,
        BrandPositioning positioning,
        BrandStatus status,
        String query
) {
}
