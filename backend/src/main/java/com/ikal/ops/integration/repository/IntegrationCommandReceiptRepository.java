package com.ikal.ops.integration.repository;

import com.ikal.ops.integration.domain.IntegrationCommandReceipt;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IntegrationCommandReceiptRepository
        extends JpaRepository<IntegrationCommandReceipt, UUID> {
    Optional<IntegrationCommandReceipt> findByIkalCompanyIdAndIdempotencyKey(
            UUID companyId, String idempotencyKey);
}
