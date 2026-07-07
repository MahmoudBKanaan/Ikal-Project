package com.ikal.ops.audit.repository;

import com.ikal.ops.audit.domain.AuditEvent;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditEventRepository extends JpaRepository<AuditEvent, UUID> {

    List<AuditEvent> findTop50ByIkalCompanyIdOrderByCreatedAtDesc(UUID ikalCompanyId);

    List<AuditEvent> findTop50ByLegalEntityIdOrderByCreatedAtDesc(UUID legalEntityId);

    List<AuditEvent> findByRequestId(UUID requestId);
}
