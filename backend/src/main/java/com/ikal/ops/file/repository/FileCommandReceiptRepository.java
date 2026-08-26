package com.ikal.ops.file.repository;
import com.ikal.ops.file.domain.FileCommandReceipt;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface FileCommandReceiptRepository extends JpaRepository<FileCommandReceipt,UUID> {
    Optional<FileCommandReceipt> findByIkalCompanyIdAndIdempotencyKey(UUID companyId,String key);
}
