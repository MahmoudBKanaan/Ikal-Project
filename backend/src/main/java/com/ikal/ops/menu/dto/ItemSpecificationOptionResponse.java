package com.ikal.ops.menu.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ItemSpecificationOptionResponse(
        UUID id,
        UUID specificationId,
        String nameEn,
        String nameAr,
        BigDecimal priceDelta,
        Integer sortOrder,
        boolean defaultOption,
        Long version) {
    public ItemSpecificationOptionResponse(UUID id, UUID specificationId, String nameEn, String nameAr,
            BigDecimal priceDelta, Integer sortOrder, boolean defaultOption) {
        this(id, specificationId, nameEn, nameAr, priceDelta, sortOrder, defaultOption, null);
    }
}
