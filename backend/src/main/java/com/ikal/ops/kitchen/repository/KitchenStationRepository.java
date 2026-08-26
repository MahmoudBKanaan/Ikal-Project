package com.ikal.ops.kitchen.repository;

import com.ikal.ops.kitchen.domain.KitchenStation;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface KitchenStationRepository extends JpaRepository<KitchenStation, UUID> {

    @Query("""
            select station
            from KitchenStation station
            where station.id = :id
              and station.deletedAt is null
            """)
    Optional<KitchenStation> findAccessibleById(@Param("id") UUID id);

    @Query("""
            select station
            from KitchenStation station
            where station.kitchenId = :kitchenId
              and station.deletedAt is null
            order by station.sortOrder asc, station.nameEn asc
            """)
    List<KitchenStation> findAccessibleByKitchenId(@Param("kitchenId") UUID kitchenId);
}
