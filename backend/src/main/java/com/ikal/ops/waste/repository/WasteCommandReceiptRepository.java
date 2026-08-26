package com.ikal.ops.waste.repository;
import com.ikal.ops.waste.domain.WasteCommandReceipt;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
public interface WasteCommandReceiptRepository extends JpaRepository<WasteCommandReceipt,UUID>{@Query("select r from WasteCommandReceipt r where r.companyId=:companyId and r.key=:key")Optional<WasteCommandReceipt> find(@Param("companyId") UUID companyId,@Param("key") String key);}
