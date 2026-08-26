package com.ikal.ops.purchasing.repository;
import com.ikal.ops.purchasing.domain.PurchaseOrderLine;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface PurchaseOrderLineRepository extends JpaRepository<PurchaseOrderLine,UUID>{List<PurchaseOrderLine> findAllByPurchaseOrderIdAndIkalCompanyIdAndDeletedAtIsNullOrderByLineNumber(UUID orderId,UUID companyId);Optional<PurchaseOrderLine> findByIdAndPurchaseOrderIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id,UUID orderId,UUID companyId);void deleteAllByPurchaseOrderId(UUID orderId);}
