package com.ikal.ops.audit.repository;

import com.ikal.ops.audit.domain.SecurityEvent;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.Repository;

/**
 * Restricted persistence surface for security events.
 *
 * <p>Creation, controlled resolution, and reads are supported. Generic deletion and bulk mutation
 * methods are intentionally absent, while database triggers enforce the same boundary.
 */
public interface SecurityEventRepository extends Repository<SecurityEvent, UUID> {

    <S extends SecurityEvent> S save(S event);

    long countByIkalCompanyIdAndResolvedAtIsNull(UUID ikalCompanyId);

    List<SecurityEvent> findTop50ByIkalCompanyIdOrderByCreatedAtDesc(UUID ikalCompanyId);

    List<SecurityEvent> findByRequestId(UUID requestId);

    List<SecurityEvent> findByIkalCompanyIdAndResolvedAtIsNullOrderByCreatedAtDesc(UUID ikalCompanyId);

    Optional<SecurityEvent> findById(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<SecurityEvent> findByIdAndIkalCompanyId(UUID id, UUID ikalCompanyId);
}
