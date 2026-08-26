package com.ikal.ops.purchasing.repository;
import com.ikal.ops.purchasing.domain.GoodsReceipt;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface GoodsReceiptRepository extends JpaRepository<GoodsReceipt,UUID>{Optional<GoodsReceipt> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id,UUID companyId);List<GoodsReceipt> findAllByIkalCompanyIdAndDeletedAtIsNullOrderByReceivedAtDesc(UUID companyId);boolean existsByIkalCompanyIdAndReceiptNumberAndDeletedAtIsNull(UUID companyId,String number);}
