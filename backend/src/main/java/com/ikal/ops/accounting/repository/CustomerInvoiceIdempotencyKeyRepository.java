package com.ikal.ops.accounting.repository;

import com.ikal.ops.accounting.domain.CustomerInvoiceIdempotencyKey;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerInvoiceIdempotencyKeyRepository
        extends JpaRepository<CustomerInvoiceIdempotencyKey, UUID> {
    Optional<CustomerInvoiceIdempotencyKey> findByIkalCompanyIdAndActorUserIdAndIdempotencyKey(
            UUID ikalCompanyId, UUID actorUserId, String idempotencyKey);
}
