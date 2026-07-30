package com.ikal.ops.menu.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record PublicItemSpecificationOptionResponse(
        UUID id, UUID specificationId, String nameEn, String nameAr, String displayName,
        BigDecimal priceDelta, Integer sortOrder, boolean defaultOption) {
}
