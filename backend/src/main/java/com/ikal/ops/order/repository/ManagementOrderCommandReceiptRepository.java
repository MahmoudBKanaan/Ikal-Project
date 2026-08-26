package com.ikal.ops.order.repository;

import com.ikal.ops.order.domain.ManagementOrderCommandReceipt;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ManagementOrderCommandReceiptRepository
        extends JpaRepository<ManagementOrderCommandReceipt, UUID> {
    Optional<ManagementOrderCommandReceipt> findByCompanyIdAndKey(UUID companyId, String key);
}
