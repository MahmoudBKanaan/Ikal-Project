package com.ikal.ops.content.service;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.content.domain.LegalDocument;
import com.ikal.ops.content.domain.LegalDocumentStatus;
import com.ikal.ops.content.repository.LegalDocumentRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.time.Clock;
import java.util.Objects;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Publishes one legal-document version while preserving a single current version per type. */
@Service
public class LegalDocumentPublicationService {
    private final LegalDocumentRepository repository;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final Clock clock;

    @Autowired
    public LegalDocumentPublicationService(
            LegalDocumentRepository repository,
            PermissionService permissionService,
            AuditService auditService) {
        this(repository, permissionService, auditService, Clock.systemUTC());
    }

    LegalDocumentPublicationService(
            LegalDocumentRepository repository,
            PermissionService permissionService,
            AuditService auditService,
            Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository is required");
        this.permissionService = Objects.requireNonNull(
                permissionService, "permissionService is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Transactional
    public LegalDocument publish(UUID legalDocumentId, CurrentUser currentUser) {
        UUID documentId = Objects.requireNonNull(
                legalDocumentId, "legalDocumentId is required");
        CurrentUser actor = Objects.requireNonNull(currentUser, "currentUser is required");
        permissionService.require(
                actor, "content.manage", RequiredScope.ikalCompany(actor.ikalCompanyId()));

        LegalDocument target = repository.findByIdAndDeletedAtIsNull(documentId)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("legal document"));
        if (target.getStatus() != LegalDocumentStatus.DRAFT) {
            throw new IllegalStateException("only a draft legal document can be published");
        }

        repository.findFirstByTypeAndStatusAndDeletedAtIsNullOrderByPublishedAtDesc(
                        target.getType(), LegalDocumentStatus.PUBLISHED)
                .filter(current -> !Objects.equals(current.getId(), target.getId()))
                .ifPresent(current -> {
                    current.archive();
                    repository.save(current);
                });

        String previousStatus = target.getStatus().name();
        target.publish(clock.instant());
        LegalDocument published = repository.save(target);
        auditService.recordPublicContentPublished(
                actor.ikalCompanyId(), null, actor.userId(), target.getId(),
                "LEGAL_DOCUMENT", previousStatus);
        return published;
    }
}
