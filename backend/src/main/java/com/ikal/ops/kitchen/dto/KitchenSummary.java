package com.ikal.ops.kitchen.dto;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.kitchen.domain.Kitchen;
import com.ikal.ops.outlet.domain.Outlet;
import java.util.UUID;

/** Server-authorized IFM-07 kitchen selector projection. */
public record KitchenSummary(
        UUID id,
        UUID ikalCompanyId,
        UUID outletId,
        UUID brandId,
        String brandNameEn,
        String brandNameAr,
        String city,
        String nameEn,
        String nameAr,
        String routingKey,
        String kitchenType,
        Integer capacityLevel,
        String status
) {
    public KitchenSummary(UUID id, UUID ikalCompanyId, UUID outletId, UUID brandId,
            String brandNameEn, String brandNameAr, String city, String nameEn, String nameAr,
            String kitchenType, Integer capacityLevel, String status) {
        this(id, ikalCompanyId, outletId, brandId, brandNameEn, brandNameAr, city,
                nameEn, nameAr, "GENERAL", kitchenType, capacityLevel, status);
    }
    public static KitchenSummary from(Kitchen kitchen, Outlet outlet, Brand brand) {
        return new KitchenSummary(
                kitchen.getId(),
                kitchen.getIkalCompanyId(),
                kitchen.getOutletId(),
                outlet.getBrandId(),
                brand.getNameEn(),
                brand.getNameAr(),
                outlet.getCity(),
                kitchen.getNameEn(),
                kitchen.getNameAr(),
                kitchen.getRoutingKey(),
                kitchen.getKitchenType().name(),
                kitchen.getCapacityLevel(),
                kitchen.getStatus().name());
    }
}
