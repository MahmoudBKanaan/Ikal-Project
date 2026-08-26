package com.ikal.ops.content.repository;

import com.ikal.ops.content.domain.ContentCommandReceipt;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContentCommandReceiptRepository extends JpaRepository<ContentCommandReceipt, UUID> {
    Optional<ContentCommandReceipt> findByCompanyIdAndKey(UUID companyId, String key);
}
