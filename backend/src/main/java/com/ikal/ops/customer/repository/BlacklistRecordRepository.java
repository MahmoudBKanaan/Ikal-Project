package com.ikal.ops.customer.repository;

import com.ikal.ops.customer.domain.BlacklistRecord;
import com.ikal.ops.customer.domain.BlacklistStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BlacklistRecordRepository extends JpaRepository<BlacklistRecord, UUID> {
    Optional<BlacklistRecord> findByIdAndDeletedAtIsNull(UUID id);

    boolean existsByCustomerIdAndStatusAndDeletedAtIsNull(
            UUID customerId, BlacklistStatus status);

    List<BlacklistRecord> findAllByCustomerIdAndDeletedAtIsNullOrderByCreatedAtDesc(
            UUID customerId);
}
