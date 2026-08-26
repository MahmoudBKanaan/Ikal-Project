package com.ikal.ops.delivery.repository;

import com.ikal.ops.delivery.domain.DeliveryCommandReceipt;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryCommandReceiptRepository extends JpaRepository<DeliveryCommandReceipt, UUID> {
    Optional<DeliveryCommandReceipt> findByCompanyIdAndKey(UUID companyId, String key);
}
