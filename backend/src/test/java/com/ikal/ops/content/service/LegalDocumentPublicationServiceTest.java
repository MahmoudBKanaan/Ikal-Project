package com.ikal.ops.content.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.content.domain.LegalDocument;
import com.ikal.ops.content.domain.LegalDocumentStatus;
import com.ikal.ops.content.domain.LegalDocumentType;
import com.ikal.ops.content.repository.LegalDocumentRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

class LegalDocumentPublicationServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-14T12:00:00Z");
    private final LegalDocumentRepository repository = mock(LegalDocumentRepository.class);
    private final PermissionService permissionService = mock(PermissionService.class);
    private final AuditService auditService = mock(AuditService.class);
    private final LegalDocumentPublicationService service = new LegalDocumentPublicationService(
            repository, permissionService, auditService, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void publishesDraftAndAuditsWithoutContentValues() throws Exception {
        CurrentUser actor = actor();
        LegalDocument draft = document("2.0");
        UUID documentId = assignId(draft);
        when(repository.findByIdAndDeletedAtIsNull(documentId)).thenReturn(Optional.of(draft));
        when(repository.findFirstByTypeAndStatusAndDeletedAtIsNullOrderByPublishedAtDesc(
                draft.getType(), LegalDocumentStatus.PUBLISHED)).thenReturn(Optional.empty());
        when(repository.save(draft)).thenReturn(draft);

        LegalDocument result = service.publish(documentId, actor);

        assertThat(result).isSameAs(draft);
        assertThat(draft.getStatus()).isEqualTo(LegalDocumentStatus.PUBLISHED);
        assertThat(draft.getPublishedAt()).isEqualTo(NOW);
        verify(permissionService).require(
                actor, "content.manage", RequiredScope.ikalCompany(actor.ikalCompanyId()));
        verify(auditService).recordPublicContentPublished(
                actor.ikalCompanyId(), null, actor.userId(), documentId,
                "LEGAL_DOCUMENT", "DRAFT");
    }

    @Test
    void archivesCurrentlyPublishedVersionBeforePublishingNewVersion() throws Exception {
        CurrentUser actor = actor();
        LegalDocument current = document("1.0");
        assignId(current);
        current.publish(NOW.minusSeconds(3600));
        LegalDocument next = current.createNextVersion(
                "2.0", "Privacy Policy v2", "سياسة الخصوصية ٢",
                "<p>Version two</p>", "<p>الإصدار الثاني</p>");
        UUID nextId = assignId(next);
        when(repository.findByIdAndDeletedAtIsNull(nextId)).thenReturn(Optional.of(next));
        when(repository.findFirstByTypeAndStatusAndDeletedAtIsNullOrderByPublishedAtDesc(
                next.getType(), LegalDocumentStatus.PUBLISHED)).thenReturn(Optional.of(current));
        when(repository.save(any(LegalDocument.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.publish(nextId, actor);

        assertThat(current.getStatus()).isEqualTo(LegalDocumentStatus.ARCHIVED);
        assertThat(current.getPublishedAt()).isEqualTo(NOW.minusSeconds(3600));
        assertThat(next.getStatus()).isEqualTo(LegalDocumentStatus.PUBLISHED);
        assertThat(next.getPublishedAt()).isEqualTo(NOW);
        verify(repository).save(current);
        verify(repository).save(next);
    }

    @Test
    void deniedPermissionPreventsDocumentLookupAndPublication() {
        CurrentUser actor = actor();
        RequiredScope scope = RequiredScope.ikalCompany(actor.ikalCompanyId());
        doThrow(new AccessDeniedException("denied"))
                .when(permissionService).require(actor, "content.manage", scope);

        assertThatThrownBy(() -> service.publish(UUID.randomUUID(), actor))
                .isInstanceOf(AccessDeniedException.class);

        verify(repository, never()).findByIdAndDeletedAtIsNull(any());
        verify(repository, never()).save(any());
        verify(auditService, never()).recordPublicContentPublished(
                any(), any(), any(), any(), any(), any());
    }

    @Test
    void missingDocumentUsesNonEnumeratingFailureWithoutAudit() {
        CurrentUser actor = actor();
        UUID documentId = UUID.randomUUID();
        when(repository.findByIdAndDeletedAtIsNull(documentId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.publish(documentId, actor))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);

        verify(repository, never()).save(any());
        verify(auditService, never()).recordPublicContentPublished(
                any(), any(), any(), any(), any(), any());
    }

    @Test
    void refusesToRepublishNonDraftDocument() throws Exception {
        CurrentUser actor = actor();
        LegalDocument published = document("1.0");
        UUID documentId = assignId(published);
        published.publish(NOW.minusSeconds(60));
        when(repository.findByIdAndDeletedAtIsNull(documentId))
                .thenReturn(Optional.of(published));

        assertThatThrownBy(() -> service.publish(documentId, actor))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("only a draft legal document can be published");

        verify(repository, never()).save(any());
        verify(auditService, never()).recordPublicContentPublished(
                any(), any(), any(), any(), any(), any());
    }

    private static LegalDocument document(String version) {
        return new LegalDocument(
                LegalDocumentType.PRIVACY_POLICY, version,
                "Privacy Policy", "سياسة الخصوصية",
                "<p>English body</p>", "<p>النص العربي</p>");
    }

    private static UUID assignId(LegalDocument document) throws Exception {
        UUID id = UUID.randomUUID();
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(document, id);
        return id;
    }

    private static CurrentUser actor() {
        return new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "content-manager",
                Set.of("content.manage"), Set.of());
    }
}
