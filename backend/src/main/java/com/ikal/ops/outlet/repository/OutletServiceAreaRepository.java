package com.ikal.ops.outlet.repository;

import com.ikal.ops.outlet.domain.OutletServiceArea;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OutletServiceAreaRepository extends JpaRepository<OutletServiceArea, UUID> {

    @Query("""
            select area
            from OutletServiceArea area
            where area.id = :id
              and area.deletedAt is null
            """)
    Optional<OutletServiceArea> findAccessibleById(@Param("id") UUID id);

    @Query("""
            select area
            from OutletServiceArea area
            where area.outletId = :outletId
              and area.deletedAt is null
            order by area.nameEn asc
            """)
    List<OutletServiceArea> findAccessibleByOutletId(@Param("outletId") UUID outletId);
}
