package com.ikal.ops.purchasing.repository;
import com.ikal.ops.purchasing.domain.GoodsReceiptLine;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface GoodsReceiptLineRepository extends JpaRepository<GoodsReceiptLine,UUID>{List<GoodsReceiptLine> findAllByGoodsReceiptIdAndIkalCompanyIdAndDeletedAtIsNullOrderById(UUID receiptId,UUID companyId);}
