package com.ikal.ops.purchasing.repository;
import com.ikal.ops.purchasing.domain.PurchaseOrder;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder,UUID>{Optional<PurchaseOrder> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id,UUID companyId);List<PurchaseOrder> findAllByIkalCompanyIdAndDeletedAtIsNullOrderByOrderDateDescOrderNumberDesc(UUID companyId);boolean existsByIkalCompanyIdAndOrderNumberAndDeletedAtIsNull(UUID companyId,String number);}
