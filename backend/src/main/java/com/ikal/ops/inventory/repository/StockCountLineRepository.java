package com.ikal.ops.inventory.repository;

import com.ikal.ops.inventory.domain.StockCountLine;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface StockCountLineRepository extends JpaRepository<StockCountLine, UUID> {
    List<StockCountLine> findAllByStockCountIdAndIkalCompanyIdAndDeletedAtIsNullOrderByItemId(UUID countId, UUID companyId);

    @Query("""
            select line from StockCountLine line
            where line.ikalCompanyId=:companyId and line.stockCountId=:countId
              and line.itemId=:itemId and line.deletedAt is null
              and ((:lotId is null and line.lotId is null) or line.lotId=:lotId)
            """)
    Optional<StockCountLine> findLine(@Param("companyId") UUID companyId,
            @Param("countId") UUID countId, @Param("itemId") UUID itemId,
            @Param("lotId") UUID lotId);
}
