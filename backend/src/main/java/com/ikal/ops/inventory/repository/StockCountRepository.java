package com.ikal.ops.inventory.repository;

import com.ikal.ops.inventory.domain.StockCount;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockCountRepository extends JpaRepository<StockCount, UUID> {
    Optional<StockCount> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id, UUID companyId);
    List<StockCount> findAllByIkalCompanyIdAndDeletedAtIsNullOrderByStartedAtDesc(UUID companyId);
}
