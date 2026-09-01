package com.ikal.ops.audit.repository;

import com.ikal.ops.audit.domain.AuditEvent;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;

/**
 * Append-only persistence surface for business audit events.
 *
 * <p>Deliberately does not extend {@code CrudRepository} or {@code JpaRepository}: exposing their
 * inherited delete and bulk-mutation methods would violate the audit-log contract. Database
 * triggers remain the final enforcement boundary.
 */
public interface AuditEventRepository extends Repository<AuditEvent, UUID> {

    <S extends AuditEvent> S save(S event);

    long countByActorUserIdAndActionAndCreatedAtGreaterThanEqual(
            UUID actorUserId, String action, Instant createdAfter);

    List<AuditEvent> findTop50ByIkalCompanyIdOrderByCreatedAtDesc(UUID ikalCompanyId);

    List<AuditEvent> findTop50ByLegalEntityIdOrderByCreatedAtDesc(UUID legalEntityId);

    List<AuditEvent> findByRequestId(UUID requestId);
}
