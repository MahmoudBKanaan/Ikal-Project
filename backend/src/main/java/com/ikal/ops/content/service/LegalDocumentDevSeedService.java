package com.ikal.ops.content.service;

import com.ikal.ops.content.domain.KnowledgeBaseLegalPolicies;
import com.ikal.ops.content.domain.KnowledgeBaseLegalPolicies.PolicyText;
import com.ikal.ops.content.domain.LegalDocument;
import com.ikal.ops.content.domain.LegalDocumentStatus;
import com.ikal.ops.content.domain.LegalDocumentType;
import com.ikal.ops.content.repository.LegalDocumentRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Publishes every SKB §23.5 legal document type from {@link KnowledgeBaseLegalPolicies}.
 *
 * <p>Dev/local only. Schema migrations never carry this business text.
 */
@Component
@Order(40)
@ConditionalOnProperty(prefix = "ikal.content", name = "seed-legal-documents", havingValue = "true")
public class LegalDocumentDevSeedService implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(LegalDocumentDevSeedService.class);

    private final LegalDocumentRepository documents;
    private final Clock clock;

    @Autowired
    public LegalDocumentDevSeedService(LegalDocumentRepository documents) {
        this(documents, Clock.systemUTC());
    }

    LegalDocumentDevSeedService(LegalDocumentRepository documents, Clock clock) {
        this.documents = Objects.requireNonNull(documents, "documents is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Instant publishedAt = clock.instant();
        int published = 0;
        for (LegalDocumentType type : LegalDocumentType.values()) {
            if (upsertPublished(type, KnowledgeBaseLegalPolicies.require(type), publishedAt)) {
                published++;
            }
        }
        log.info("Published {} knowledge-base legal document types", published);
    }

    private boolean upsertPublished(LegalDocumentType type, PolicyText text, Instant publishedAt) {
        LegalDocument current = documents
                .findFirstByTypeAndStatusAndDeletedAtIsNullOrderByPublishedAtDesc(
                        type, LegalDocumentStatus.PUBLISHED)
                .orElse(null);
        if (current != null) {
            current.update(
                    current.getDocumentVersion(),
                    text.titleEn(),
                    text.titleAr(),
                    text.bodyEn(),
                    text.bodyAr());
            documents.save(current);
            return true;
        }

        LegalDocument created = documents
                .findByTypeAndDocumentVersionAndDeletedAtIsNull(
                        type, KnowledgeBaseLegalPolicies.DOCUMENT_VERSION)
                .orElseGet(() -> new LegalDocument(
                        type,
                        KnowledgeBaseLegalPolicies.DOCUMENT_VERSION,
                        text.titleEn(),
                        text.titleAr(),
                        text.bodyEn(),
                        text.bodyAr()));
        created.update(
                created.getDocumentVersion(),
                text.titleEn(),
                text.titleAr(),
                text.bodyEn(),
                text.bodyAr());
        if (created.getStatus() == LegalDocumentStatus.ARCHIVED) {
            created.moveToDraft();
        }
        if (created.getStatus() != LegalDocumentStatus.PUBLISHED) {
            created.publish(publishedAt);
        }
        documents.save(created);
        return true;
    }
}
