package com.ikal.ops.audit.repository;

import com.ikal.ops.audit.domain.SecurityEvent;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface SecurityEventRepository extends JpaRepository<SecurityEvent, UUID> {
    long countByIkalCompanyIdAndResolvedAtIsNull(UUID ikalCompanyId);


    List<SecurityEvent> findTop50ByIkalCompanyIdOrderByCreatedAtDesc(UUID ikalCompanyId);

    List<SecurityEvent> findByRequestId(UUID requestId);

    List<SecurityEvent> findByIkalCompanyIdAndResolvedAtIsNullOrderByCreatedAtDesc(UUID ikalCompanyId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<SecurityEvent> findByIdAndIkalCompanyId(UUID id, UUID ikalCompanyId);
}
