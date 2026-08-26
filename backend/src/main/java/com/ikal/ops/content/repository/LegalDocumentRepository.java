package com.ikal.ops.content.repository;

import com.ikal.ops.content.domain.LegalDocument;
import com.ikal.ops.content.domain.LegalDocumentStatus;
import com.ikal.ops.content.domain.LegalDocumentType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LegalDocumentRepository extends JpaRepository<LegalDocument, UUID> {
    Optional<LegalDocument> findByIdAndDeletedAtIsNull(UUID id);

    Optional<LegalDocument> findByTypeAndDocumentVersionAndDeletedAtIsNull(
            LegalDocumentType type, String documentVersion);

    Optional<LegalDocument> findFirstByTypeAndStatusAndDeletedAtIsNullOrderByPublishedAtDesc(
            LegalDocumentType type, LegalDocumentStatus status);

    List<LegalDocument> findAllByTypeAndDeletedAtIsNullOrderByCreatedAtDesc(LegalDocumentType type);

    List<LegalDocument> findAllByStatusAndDeletedAtIsNullOrderByTypeAsc(LegalDocumentStatus status);

    List<LegalDocument> findAllByDeletedAtIsNullOrderByCreatedAtDesc();
}
