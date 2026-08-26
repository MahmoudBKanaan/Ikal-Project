package com.ikal.ops.menu.repository;

import com.ikal.ops.menu.domain.BranchAvailability;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BranchAvailabilityRepository extends JpaRepository<BranchAvailability, UUID> {

    @Query("""
            select availability from BranchAvailability availability
            where availability.id = :id and availability.deletedAt is null
            """)
    Optional<BranchAvailability> findAccessibleById(@Param("id") UUID id);

    @Query("""
            select availability
            from BranchAvailability availability
            where availability.menuItemId = :menuItemId
              and availability.outletId = :outletId
              and availability.deletedAt is null
            """)
    Optional<BranchAvailability> findAccessibleByMenuItemIdAndOutletId(
            @Param("menuItemId") UUID menuItemId,
            @Param("outletId") UUID outletId);

    @Query("""
            select availability
            from BranchAvailability availability
            where availability.outletId = :outletId
              and availability.deletedAt is null
              and (:available is null or availability.available = :available)
            order by availability.menuItemId asc
            """)
    List<BranchAvailability> findAccessibleByOutletId(
            @Param("outletId") UUID outletId,
            @Param("available") Boolean available);

    @Query("""
            select availability from BranchAvailability availability
            where availability.menuItemId = :menuItemId
              and availability.deletedAt is null
            order by availability.outletId asc
            """)
    List<BranchAvailability> findAccessibleByMenuItemId(
            @Param("menuItemId") UUID menuItemId);

    @Query("""
            select availability from BranchAvailability availability
            where availability.menuItemId in :menuItemIds
              and availability.deletedAt is null
            order by availability.menuItemId asc, availability.outletId asc
            """)
    List<BranchAvailability> findAccessibleByMenuItemIds(
            @Param("menuItemIds") Collection<UUID> menuItemIds);
}
