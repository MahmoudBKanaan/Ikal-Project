package com.ikal.ops.menu.dto;

import com.ikal.ops.menu.domain.SpecificationType;
import java.math.BigDecimal;
import java.util.UUID;

public record ValidatedSpecificationOption(
        UUID specificationId,
        SpecificationType specificationType,
        String specificationNameEn,
        String specificationNameAr,
        UUID optionId,
        String optionNameEn,
        String optionNameAr,
        BigDecimal priceDelta) {
}
