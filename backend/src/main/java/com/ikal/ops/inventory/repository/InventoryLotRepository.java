package com.ikal.ops.inventory.repository;

import com.ikal.ops.inventory.domain.InventoryLot;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InventoryLotRepository extends JpaRepository<InventoryLot, UUID> {
  Optional<InventoryLot> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id, UUID companyId);

  Optional<InventoryLot> findByIkalCompanyIdAndInventoryItemIdAndLotNumberAndDeletedAtIsNull(
      UUID companyId, UUID itemId, String lotNumber);

  List<InventoryLot> findAllByIkalCompanyIdAndInventoryItemIdAndDeletedAtIsNullOrderByExpiryDateAsc(
      UUID companyId, UUID itemId);

  List<InventoryLot> findAllByIkalCompanyIdAndDeletedAtIsNullOrderByExpiryDateAsc(UUID companyId);
}
