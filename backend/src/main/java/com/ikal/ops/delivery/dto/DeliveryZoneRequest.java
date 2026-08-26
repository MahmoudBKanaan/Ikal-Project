package com.ikal.ops.delivery.dto;

import com.ikal.ops.delivery.domain.DeliveryGeometryType;
import com.ikal.ops.delivery.domain.DeliveryZoneStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;

public record DeliveryZoneRequest(
        @NotNull UUID outletId,
        @NotBlank @Pattern(regexp = "[A-Za-z0-9][A-Za-z0-9_-]{0,79}") String code,
        @NotBlank @Size(max = 255) String nameEn,
        @NotBlank @Size(max = 255) String nameAr,
        @NotNull DeliveryGeometryType geometryType,
        BigDecimal centerLatitude,
        BigDecimal centerLongitude,
        BigDecimal radiusKm,
        @Size(max = 20000) String geoJson,
        @NotBlank @Pattern(regexp = "(?:0|[1-9][0-9]{0,14})(?:\\.[0-9]{1,4})?") String deliveryFee,
        @NotBlank @Pattern(regexp = "(?:0|[1-9][0-9]{0,14})(?:\\.[0-9]{1,4})?") String minimumOrder,
        int estimatedMinutes,
        @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency,
        @NotNull DeliveryZoneStatus status) {
    public BigDecimal decimalDeliveryFee() { return new BigDecimal(deliveryFee); }
    public BigDecimal decimalMinimumOrder() { return new BigDecimal(minimumOrder); }
}
