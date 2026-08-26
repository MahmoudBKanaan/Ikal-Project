package com.ikal.ops.content.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.content.domain.LegalDocument;
import com.ikal.ops.content.domain.LegalDocumentStatus;
import com.ikal.ops.content.domain.LegalDocumentType;
import com.ikal.ops.content.dto.PublicLegalDocumentResponse;
import com.ikal.ops.content.repository.LegalDocumentRepository;
import java.lang.reflect.Field;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class PublicLegalDocumentQueryServiceTest {
    @Mock private LegalDocumentRepository documents;
    private PublicLegalDocumentQueryService service;

    @BeforeEach
    void setUp() {
        service = new PublicLegalDocumentQueryService(documents);
    }

    @Test
    void listsOnlyPublishedNonDeletedDocuments() throws Exception {
        LegalDocument document = publishedDocument();
        when(documents.findAllByStatusAndDeletedAtIsNullOrderByTypeAsc(LegalDocumentStatus.PUBLISHED))
                .thenReturn(java.util.List.of(document));

        assertThat(service.listPublished("en"))
                .extracting(PublicLegalDocumentResponse::type)
                .containsExactly(LegalDocumentType.PRIVACY_POLICY);
        assertThat(service.listPublished("ar").getFirst().title()).isEqualTo("سياسة الخصوصية");
    }

    @Test
    void returnsLatestPublishedNonDeletedDocumentByNormalizedType() throws Exception {
        LegalDocument document = publishedDocument();
        when(documents.findFirstByTypeAndStatusAndDeletedAtIsNullOrderByPublishedAtDesc(
                        LegalDocumentType.PRIVACY_POLICY, LegalDocumentStatus.PUBLISHED))
                .thenReturn(Optional.of(document));

        PublicLegalDocumentResponse response = service.getByType("privacy-policy", "en-SA");

        assertThat(response.type()).isEqualTo(LegalDocumentType.PRIVACY_POLICY);
        assertThat(response.version()).isEqualTo("2.0");
        assertThat(response.title()).isEqualTo("Privacy policy");
        assertThat(response.body()).isEqualTo("<p>English policy</p>");
        assertThat(response.publishedAt()).isEqualTo(Instant.parse("2026-07-14T12:00:00Z"));
        verify(documents).findFirstByTypeAndStatusAndDeletedAtIsNullOrderByPublishedAtDesc(
                LegalDocumentType.PRIVACY_POLICY, LegalDocumentStatus.PUBLISHED);
    }

    @Test
    void localizesTitleAndBodyToArabic() throws Exception {
        LegalDocument document = publishedDocument();
        when(documents.findFirstByTypeAndStatusAndDeletedAtIsNullOrderByPublishedAtDesc(
                        LegalDocumentType.PRIVACY_POLICY, LegalDocumentStatus.PUBLISHED))
                .thenReturn(Optional.of(document));

        PublicLegalDocumentResponse response = service.getByType("PRIVACY_POLICY", "ar-SA");

        assertThat(response.title()).isEqualTo("سياسة الخصوصية");
        assertThat(response.body()).isEqualTo("<p>سياسة عربية</p>");
    }

    @Test
    void unpublishedOrMissingTypeUsesNonEnumeratingOutcome() {
        when(documents.findFirstByTypeAndStatusAndDeletedAtIsNullOrderByPublishedAtDesc(
                        LegalDocumentType.REFUND_POLICY, LegalDocumentStatus.PUBLISHED))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getByType("REFUND_POLICY", "en"))
                .isInstanceOf(NotFoundOrAccessDeniedException.class)
                .hasMessage("legal_document.not_found_or_access_denied");
    }

    @Test
    void failsClosedIfRepositoryUnexpectedlyReturnsDraftDocument() {
        LegalDocument draft = new LegalDocument(
                LegalDocumentType.REFUND_POLICY, "1.0", "Refund", "الاسترداد",
                "Draft body", "مسودة");
        when(documents.findFirstByTypeAndStatusAndDeletedAtIsNullOrderByPublishedAtDesc(
                        LegalDocumentType.REFUND_POLICY, LegalDocumentStatus.PUBLISHED))
                .thenReturn(Optional.of(draft));

        assertThatThrownBy(() -> service.getByType("REFUND_POLICY", "en"))
                .isInstanceOf(NotFoundOrAccessDeniedException.class)
                .hasMessage("legal_document.not_found_or_access_denied");
    }

    @Test
    void invalidTypeDoesNotQueryDatabaseOrRevealSupportedValues() {
        assertThatThrownBy(() -> service.getByType("secret-policy", "en"))
                .isInstanceOf(NotFoundOrAccessDeniedException.class)
                .hasMessage("legal_document.not_found_or_access_denied");
        verifyNoInteractions(documents);
    }

    @Test
    void publicProjectionDoesNotExposeBilingualFieldsOrStatus() {
        assertThat(PublicLegalDocumentResponse.class.getRecordComponents())
                .extracting(component -> component.getName())
                .contains("title", "body", "version", "publishedAt")
                .doesNotContain("titleEn", "titleAr", "bodyEn", "bodyAr", "status");
    }

    private static LegalDocument publishedDocument() throws Exception {
        LegalDocument document = new LegalDocument(
                LegalDocumentType.PRIVACY_POLICY,
                "2.0",
                "Privacy policy",
                "سياسة الخصوصية",
                "<p>English policy</p>",
                "<p>سياسة عربية</p>");
        setId(document, UUID.randomUUID());
        document.publish(Instant.parse("2026-07-14T12:00:00Z"));
        return document;
    }

    private static void setId(BaseEntity entity, UUID id) throws Exception {
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
