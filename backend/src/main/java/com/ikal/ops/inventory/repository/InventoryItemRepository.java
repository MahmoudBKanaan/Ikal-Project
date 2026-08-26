package com.ikal.ops.inventory.repository;

import com.ikal.ops.inventory.domain.InventoryItem;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InventoryItemRepository extends JpaRepository<InventoryItem, UUID> {
    Optional<InventoryItem> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id, UUID companyId);
    List<InventoryItem> findAllByIkalCompanyIdAndDeletedAtIsNullOrderByNameEn(UUID companyId);
    boolean existsByIkalCompanyIdAndCodeAndDeletedAtIsNull(UUID companyId, String code);
    boolean existsByIkalCompanyIdAndProductVariantIdAndDeletedAtIsNull(UUID companyId, UUID variantId);
}
