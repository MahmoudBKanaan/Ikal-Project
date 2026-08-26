package com.ikal.ops.inventory.repository;

import com.ikal.ops.inventory.domain.InventoryCommandReceipt;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface InventoryCommandReceiptRepository extends JpaRepository<InventoryCommandReceipt, UUID> {
    @Query("select receipt from InventoryCommandReceipt receipt where receipt.companyId=:companyId and receipt.key=:key")
    Optional<InventoryCommandReceipt> find(@Param("companyId") UUID companyId, @Param("key") String key);
}
