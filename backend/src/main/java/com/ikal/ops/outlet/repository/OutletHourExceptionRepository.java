package com.ikal.ops.outlet.repository;

import com.ikal.ops.outlet.domain.OutletHourException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OutletHourExceptionRepository extends JpaRepository<OutletHourException, UUID> {

    @Query("""
            select exception
            from OutletHourException exception
            where exception.outletId = :outletId
              and exception.deletedAt is null
            order by exception.exceptionDate asc
            """)
    List<OutletHourException> findAccessibleByOutletId(@Param("outletId") UUID outletId);

    @Query("""
            select exception
            from OutletHourException exception
            where exception.outletId = :outletId
              and exception.exceptionDate = :exceptionDate
              and exception.deletedAt is null
            """)
    Optional<OutletHourException> findAccessibleByOutletIdAndDate(
            @Param("outletId") UUID outletId, @Param("exceptionDate") LocalDate exceptionDate);
}
