package com.ikal.ops.outlet.repository;

import com.ikal.ops.outlet.domain.OutletOperatingHour;
import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OutletOperatingHourRepository extends JpaRepository<OutletOperatingHour, UUID> {

    @Query("""
            select hours
            from OutletOperatingHour hours
            where hours.outletId = :outletId
              and hours.deletedAt is null
            order by hours.dayOfWeek asc
            """)
    List<OutletOperatingHour> findAccessibleByOutletId(@Param("outletId") UUID outletId);

    @Query("""
            select hours
            from OutletOperatingHour hours
            where hours.outletId = :outletId
              and hours.dayOfWeek = :dayOfWeek
              and hours.deletedAt is null
            """)
    Optional<OutletOperatingHour> findAccessibleByOutletIdAndDay(
            @Param("outletId") UUID outletId, @Param("dayOfWeek") DayOfWeek dayOfWeek);
}
