package com.ikal.ops.purchasing.repository;
import com.ikal.ops.purchasing.domain.PurchasingCommandReceipt;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface PurchasingCommandReceiptRepository extends JpaRepository<PurchasingCommandReceipt,UUID>{@Query("select r from PurchasingCommandReceipt r where r.companyId=:companyId and r.key=:key") Optional<PurchasingCommandReceipt> find(@Param("companyId") UUID companyId,@Param("key") String key);}
