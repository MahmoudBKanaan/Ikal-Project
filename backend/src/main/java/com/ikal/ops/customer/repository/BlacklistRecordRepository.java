package com.ikal.ops.customer.repository;

import com.ikal.ops.customer.domain.BlacklistRecord;
import com.ikal.ops.customer.domain.BlacklistStatus;
import com.ikal.ops.security.ScopeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BlacklistRecordRepository extends JpaRepository<BlacklistRecord, UUID> {
    Optional<BlacklistRecord> findByIdAndDeletedAtIsNull(UUID id);

    boolean existsByCustomerIdAndScopeTypeAndScopeIdAndStatusAndDeletedAtIsNull(
            UUID customerId, ScopeType scopeType, UUID scopeId, BlacklistStatus status);

    List<BlacklistRecord> findAllByCustomerIdAndDeletedAtIsNullOrderByCreatedAtDesc(
            UUID customerId);

    List<BlacklistRecord> findAllByCustomerIdAndStatusAndDeletedAtIsNull(
            UUID customerId, BlacklistStatus status);

    @Query("""
            select record from BlacklistRecord record, Customer customer
            where record.customerId = customer.id
              and customer.ikalCompanyId = :companyId
              and record.deletedAt is null
            order by record.createdAt desc
            """)
    List<BlacklistRecord> findAllVisibleForCompany(@Param("companyId") UUID companyId);
}
