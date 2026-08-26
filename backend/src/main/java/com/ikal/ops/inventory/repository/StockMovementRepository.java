package com.ikal.ops.inventory.repository;

import com.ikal.ops.inventory.domain.StockMovement;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface StockMovementRepository extends JpaRepository<StockMovement, UUID> {
    @Query("""
            select movement from StockMovement movement
            where movement.companyId = :companyId
              and (:itemId is null or movement.itemId = :itemId)
              and (:locationId is null or movement.locationId = :locationId)
              and (:lotId is null or movement.lotId = :lotId)
            order by movement.occurredAt desc, movement.id desc
            """)
    List<StockMovement> search(@Param("companyId") UUID companyId, @Param("itemId") UUID itemId,
            @Param("locationId") UUID locationId, @Param("lotId") UUID lotId);

    @Query(value = """
            SELECT COALESCE(SUM(quantity_delta),0) FROM stock_movements
            WHERE ikal_company_id=:companyId AND inventory_item_id=:itemId
              AND storage_location_id=:locationId
              AND ((:lotId IS NULL AND inventory_lot_id IS NULL) OR inventory_lot_id=:lotId)
            """, nativeQuery = true)
    BigDecimal balance(@Param("companyId") UUID companyId, @Param("itemId") UUID itemId,
            @Param("locationId") UUID locationId, @Param("lotId") UUID lotId);

    @Query(value = """
            SELECT storage_location_id AS "locationId", inventory_item_id AS "itemId",
                   inventory_lot_id AS "lotId", quantity
            FROM inventory_balances
            WHERE ikal_company_id=:companyId
              AND (:locationId IS NULL OR storage_location_id=:locationId)
              AND (:itemId IS NULL OR inventory_item_id=:itemId)
            ORDER BY storage_location_id, inventory_item_id, inventory_lot_id NULLS FIRST
            """, nativeQuery = true)
    List<InventoryBalanceProjection> balances(@Param("companyId") UUID companyId,
            @Param("locationId") UUID locationId, @Param("itemId") UUID itemId);
}
