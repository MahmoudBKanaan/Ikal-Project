package com.ikal.ops.content.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.content.domain.KnowledgeBaseLegalPolicies;
import com.ikal.ops.content.domain.LegalDocument;
import com.ikal.ops.content.domain.LegalDocumentStatus;
import com.ikal.ops.content.domain.LegalDocumentType;
import com.ikal.ops.content.repository.LegalDocumentRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class LegalDocumentDevSeedServiceTest {
    @Mock private LegalDocumentRepository documents;

    @Test
    void publishesEveryKnowledgeBasePolicyWhenNoneExist() {
        when(documents.findFirstByTypeAndStatusAndDeletedAtIsNullOrderByPublishedAtDesc(
                        any(), any()))
                .thenReturn(Optional.empty());
        when(documents.findByTypeAndDocumentVersionAndDeletedAtIsNull(any(), any()))
                .thenReturn(Optional.empty());
        when(documents.save(any(LegalDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));
        Clock clock = Clock.fixed(Instant.parse("2026-08-15T09:00:00Z"), ZoneOffset.UTC);

        new LegalDocumentDevSeedService(documents, clock).run(new DefaultApplicationArguments());

        ArgumentCaptor<LegalDocument> saved = ArgumentCaptor.forClass(LegalDocument.class);
        verify(documents, times(LegalDocumentType.values().length)).save(saved.capture());
        assertThat(saved.getAllValues())
                .extracting(LegalDocument::getType)
                .containsExactlyInAnyOrder(LegalDocumentType.values());
        assertThat(saved.getAllValues())
                .allMatch(document -> document.getStatus() == LegalDocumentStatus.PUBLISHED)
                .allMatch(document -> document.getDocumentVersion()
                        .equals(KnowledgeBaseLegalPolicies.DOCUMENT_VERSION))
                .allMatch(document -> document.getBodyEn().contains("<h2>"));
    }

    @Test
    void updatesAlreadyPublishedDocumentsInPlace() {
        LegalDocument published = new LegalDocument(
                LegalDocumentType.PRIVACY_POLICY,
                "dev-1.0",
                "Synthetic privacy notice",
                "إشعار خصوصية اصطناعي",
                "Development-only sample policy.",
                "سياسة نموذجية للتطوير فقط.");
        published.publish(Instant.parse("2026-01-01T00:00:00Z"));
        when(documents.findFirstByTypeAndStatusAndDeletedAtIsNullOrderByPublishedAtDesc(
                        LegalDocumentType.PRIVACY_POLICY, LegalDocumentStatus.PUBLISHED))
                .thenReturn(Optional.of(published));
        when(documents.findFirstByTypeAndStatusAndDeletedAtIsNullOrderByPublishedAtDesc(
                        org.mockito.ArgumentMatchers.argThat(type -> type != LegalDocumentType.PRIVACY_POLICY),
                        any()))
                .thenReturn(Optional.empty());
        when(documents.findByTypeAndDocumentVersionAndDeletedAtIsNull(any(), any()))
                .thenReturn(Optional.empty());
        when(documents.save(any(LegalDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));

        new LegalDocumentDevSeedService(documents, Clock.systemUTC())
                .run(new DefaultApplicationArguments());

        assertThat(published.getTitleEn()).isEqualTo("Privacy policy");
        assertThat(published.getDocumentVersion()).isEqualTo("dev-1.0");
        assertThat(published.getBodyEn()).contains("PDPL");
    }
}
