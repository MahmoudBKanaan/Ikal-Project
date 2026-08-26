package com.ikal.ops.content.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.common.i18n.LocalizedDisplayFieldResolver;
import com.ikal.ops.content.domain.LegalDocument;
import com.ikal.ops.content.domain.LegalDocumentStatus;
import com.ikal.ops.content.domain.LegalDocumentType;
import com.ikal.ops.content.dto.PublicLegalDocumentResponse;
import com.ikal.ops.content.repository.LegalDocumentRepository;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read-only lookup of the current published legal-document version. */
@Service
public class PublicLegalDocumentQueryService {
    private final LegalDocumentRepository documents;

    public PublicLegalDocumentQueryService(LegalDocumentRepository documents) {
        this.documents = Objects.requireNonNull(documents, "documents is required");
    }

    @Transactional(readOnly = true)
    public List<PublicLegalDocumentResponse> listPublished(String locale) {
        return documents
                .findAllByStatusAndDeletedAtIsNullOrderByTypeAsc(LegalDocumentStatus.PUBLISHED)
                .stream()
                .filter(PublicLegalDocumentQueryService::isPublished)
                .map(document -> toResponse(document, locale))
                .toList();
    }

    @Transactional(readOnly = true)
    public PublicLegalDocumentResponse getByType(String type, String locale) {
        LegalDocumentType documentType = parseType(type);
        var document = documents
                .findFirstByTypeAndStatusAndDeletedAtIsNullOrderByPublishedAtDesc(
                        documentType, LegalDocumentStatus.PUBLISHED)
                .filter(PublicLegalDocumentQueryService::isPublished)
                .orElseThrow(PublicLegalDocumentQueryService::notFound);

        return toResponse(document, locale);
    }

    private static PublicLegalDocumentResponse toResponse(LegalDocument document, String locale) {
        return new PublicLegalDocumentResponse(
                document.getType(),
                document.getDocumentVersion(),
                LocalizedDisplayFieldResolver.displayTitle(
                        document.getTitleAr(), document.getTitleEn(), locale),
                LocalizedDisplayFieldResolver.resolve(
                        document.getBodyAr(), document.getBodyEn(), locale),
                document.getPublishedAt());
    }

    private static boolean isPublished(LegalDocument candidate) {
        return candidate.getStatus() == LegalDocumentStatus.PUBLISHED
                && candidate.getPublishedAt() != null
                && !candidate.isDeleted();
    }

    private static LegalDocumentType parseType(String value) {
        if (value == null || value.isBlank()) {
            throw notFound();
        }
        try {
            return LegalDocumentType.valueOf(
                    value.trim().replace('-', '_').toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw notFound();
        }
    }

    private static NotFoundOrAccessDeniedException notFound() {
        return NotFoundOrAccessDeniedException.forResource("legal_document");
    }
}
