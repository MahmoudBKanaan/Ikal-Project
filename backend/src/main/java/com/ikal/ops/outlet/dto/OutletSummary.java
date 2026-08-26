package com.ikal.ops.outlet.dto;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.outlet.domain.Outlet;
import java.util.List;
import java.util.UUID;

/** Server-authorized IFM-07 outlet selector projection. */
public record OutletSummary(
        UUID id,
        UUID ikalCompanyId,
        UUID legalEntityId,
        String legalEntityNameEn,
        String legalEntityNameAr,
        UUID brandId,
        String brandNameEn,
        String brandNameAr,
        String nameEn,
        String nameAr,
        String outletType,
        String city,
        String status,
        List<OutletHoursResponse.WeeklyHour> weeklyHours
) {
    public OutletSummary {
        weeklyHours = weeklyHours == null ? List.of() : List.copyOf(weeklyHours);
    }

    public static OutletSummary from(
            Outlet outlet,
            Brand brand,
            LegalEntity legalEntity,
            List<OutletHoursResponse.WeeklyHour> weeklyHours) {
        return new OutletSummary(
                outlet.getId(),
                outlet.getIkalCompanyId(),
                outlet.getLegalEntityId(),
                legalEntity == null ? null : legalEntity.getLegalNameEn(),
                legalEntity == null ? null : legalEntity.getLegalNameAr(),
                outlet.getBrandId(),
                brand.getNameEn(),
                brand.getNameAr(),
                outlet.getNameEn(),
                outlet.getNameAr(),
                outlet.getOutletType().name(),
                outlet.getCity(),
                outlet.getStatus().name(),
                weeklyHours);
    }
}
