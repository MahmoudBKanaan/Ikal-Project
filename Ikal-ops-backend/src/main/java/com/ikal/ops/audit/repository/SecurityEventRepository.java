package com.ikal.ops.audit.repository;

import com.ikal.ops.audit.domain.SecurityEvent;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SecurityEventRepository extends JpaRepository<SecurityEvent, UUID> {

    List<SecurityEvent> findTop50ByIkalCompanyIdOrderByCreatedAtDesc(UUID ikalCompanyId);

    List<SecurityEvent> findByRequestId(UUID requestId);

    List<SecurityEvent> findByIkalCompanyIdAndResolvedAtIsNullOrderByCreatedAtDesc(UUID ikalCompanyId);
}
