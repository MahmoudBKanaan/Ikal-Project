package com.ikal.ops.content.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.content.domain.ContentBlock;
import com.ikal.ops.content.domain.ContentBlockType;
import com.ikal.ops.content.domain.LegalDocument;
import com.ikal.ops.content.domain.LegalDocumentType;
import com.ikal.ops.content.domain.Page;
import com.ikal.ops.content.domain.PageType;
import com.ikal.ops.content.repository.BannerRepository;
import com.ikal.ops.content.repository.ContentBlockRepository;
import com.ikal.ops.content.repository.FAQRepository;
import com.ikal.ops.content.repository.LegalDocumentRepository;
import com.ikal.ops.content.repository.PageRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.lang.reflect.Field;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultContentManagementServiceTest {
    @Mock private PageRepository pages;
    @Mock private ContentBlockRepository blocks;
    @Mock private BannerRepository banners;
    @Mock private FAQRepository faqs;
    @Mock private LegalDocumentRepository legalDocuments;
    @Mock private PermissionService permissions;
    @Mock private AuditService audits;

    private final UUID companyId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();
    private final CurrentUser user = new CurrentUser(
            userId, companyId, "subject", Set.of("content.manage"), Set.of());
    private DefaultContentManagementService service;

    @BeforeEach
    void setUp() {
        service = new DefaultContentManagementService(
                pages, blocks, banners, faqs, legalDocuments, permissions, audits,
                Clock.fixed(Instant.parse("2026-07-14T12:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void deniedContentPermissionStopsReadsAndMutationsBeforeRepositoryAccess() {
        RequiredScope companyScope = RequiredScope.ikalCompany(companyId);
        doThrow(new AccessDeniedException("denied"))
                .when(permissions).requireAny(user,
                        List.of("content.manage", "content.publish", "content.preview", "content.read",
                                "legal.publish"),
                        companyScope);
        doThrow(new AccessDeniedException("denied"))
                .when(permissions).require(user, "content.manage", companyScope);

        assertThatThrownBy(() -> service.listPages(user))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.createPage(
                        "about", "About", "من نحن", PageType.ABOUT, user))
                .isInstanceOf(AccessDeniedException.class);

        verify(permissions).requireAny(user,
                List.of("content.manage", "content.publish", "content.preview", "content.read",
                        "legal.publish"),
                companyScope);
        verify(permissions).require(user, "content.manage", companyScope);
        verifyNoInteractions(pages, blocks, banners, faqs, legalDocuments, audits);
    }

    @Test
    void listsOnlyNonDeletedPagesInSlugOrder() throws Exception {
        Page page = withId(new Page("about", "About", "من نحن", PageType.ABOUT));
        when(pages.findAllByDeletedAtIsNullOrderBySlugAsc()).thenReturn(List.of(page));

        assertThat(service.listPages(user)).containsExactly(page);

        verify(permissions).requireAny(user,
                List.of("content.manage", "content.publish", "content.preview", "content.read",
                        "legal.publish"),
                RequiredScope.ikalCompany(companyId));
        verify(pages).findAllByDeletedAtIsNullOrderBySlugAsc();
    }

    @Test
    void searchesPublicContentPagesUsingArabicQueryAfterAuthorization() throws Exception {
        Page page = withId(new Page("about", "About", "مِنْ نَحــن", PageType.ABOUT));
        when(pages.searchAccessible("من نحن")).thenReturn(List.of(page));

        assertThat(service.listPages("  من نحن  ", user)).containsExactly(page);

        verify(permissions).requireAny(user,
                List.of("content.manage", "content.publish", "content.preview", "content.read",
                        "legal.publish"),
                RequiredScope.ikalCompany(companyId));
        verify(pages).searchAccessible("من نحن");
    }

    @Test
    void createsPageAfterCompanyScopedPermissionAndAuditsMetadataOnly() throws Exception {
        when(pages.existsBySlugAndDeletedAtIsNull("about-us")).thenReturn(false);
        when(pages.save(any(Page.class))).thenAnswer(invocation -> withId(invocation.getArgument(0)));

        Page page = service.createPage(
                " ABOUT-US ", "About us", "من نحن", PageType.ABOUT, user);

        assertThat(page.getSlug()).isEqualTo("about-us");
        verify(permissions).require(user, "content.manage", RequiredScope.ikalCompany(companyId));
        ArgumentCaptor<AuditCommand> audit = ArgumentCaptor.forClass(AuditCommand.class);
        verify(audits).record(audit.capture());
        assertThat(audit.getValue().action()).isEqualTo("content.page.created");
        assertThat(audit.getValue().resourceType()).isEqualTo("PAGE");
        assertThat(audit.getValue().detailsJson()).isNull();
    }

    @Test
    void rejectsDuplicatePageSlugWithoutSavingOrAuditing() {
        when(pages.existsBySlugAndDeletedAtIsNull("about-us")).thenReturn(true);

        assertThatThrownBy(() -> service.createPage(
                        "about-us", "About", "من نحن", PageType.ABOUT, user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("slug is already in use");
        verify(pages, never()).save(any());
        verifyNoInteractions(audits);
    }

    @Test
    void updatesPageWithNormalizedUniqueSlugAndRecordsMetadataOnlyAudit() throws Exception {
        UUID pageId = UUID.randomUUID();
        Page page = withId(new Page("about", "About", "من نحن", PageType.ABOUT), pageId);
        when(pages.findByIdAndDeletedAtIsNull(pageId)).thenReturn(Optional.of(page));
        when(pages.findBySlugAndDeletedAtIsNull("our-services")).thenReturn(Optional.empty());
        when(pages.save(page)).thenReturn(page);

        Page result = service.updatePage(pageId, " OUR-SERVICES ", "Our services", "خدماتنا",
                PageType.SERVICES, user);

        assertThat(result.getSlug()).isEqualTo("our-services");
        assertThat(result.getTitleEn()).isEqualTo("Our services");
        assertThat(result.getTitleAr()).isEqualTo("خدماتنا");
        assertThat(result.getPageType()).isEqualTo(PageType.SERVICES);
        ArgumentCaptor<AuditCommand> audit = ArgumentCaptor.forClass(AuditCommand.class);
        verify(audits).record(audit.capture());
        assertThat(audit.getValue().action()).isEqualTo("content.page.updated");
        assertThat(audit.getValue().resourceId()).isEqualTo(pageId);
        assertThat(audit.getValue().detailsJson()).isNull();
    }

    @Test
    void conflictingPageSlugDoesNotPartiallyMutateOrAuditUpdate() throws Exception {
        UUID pageId = UUID.randomUUID();
        Page page = withId(new Page("about", "About", "من نحن", PageType.ABOUT), pageId);
        Page conflicting = withId(new Page(
                "our-services", "Services", "الخدمات", PageType.SERVICES));
        when(pages.findByIdAndDeletedAtIsNull(pageId)).thenReturn(Optional.of(page));
        when(pages.findBySlugAndDeletedAtIsNull("our-services"))
                .thenReturn(Optional.of(conflicting));

        assertThatThrownBy(() -> service.updatePage(pageId, "our-services", "Changed", "تغيير",
                        PageType.SERVICES, user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("slug is already in use");

        assertThat(page.getSlug()).isEqualTo("about");
        assertThat(page.getTitleEn()).isEqualTo("About");
        verify(pages, never()).save(page);
        verifyNoInteractions(audits);
    }

    @Test
    void createsBlockOnlyForExistingNonDeletedPageAndEnforcesPerPageKeyUniqueness()
            throws Exception {
        UUID pageId = UUID.randomUUID();
        Page page = withId(new Page("about", "About", "من نحن", PageType.ABOUT), pageId);
        when(pages.findByIdAndDeletedAtIsNull(pageId)).thenReturn(Optional.of(page));
        when(blocks.existsByPageIdAndBlockKeyAndDeletedAtIsNull(pageId, "hero"))
                .thenReturn(false);
        when(blocks.save(any(ContentBlock.class)))
                .thenAnswer(invocation -> withId(invocation.getArgument(0)));

        ContentBlock block = service.createContentBlock(
                pageId, " hero ", "<p>Welcome</p>", "<p>مرحبا</p>",
                ContentBlockType.RICH_TEXT, 0, user);

        assertThat(block.getPageId()).isEqualTo(pageId);
        assertThat(block.getBlockKey()).isEqualTo("hero");
        verify(audits).record(any(AuditCommand.class));
    }

    @Test
    void publishesPageAtInjectedClockAndUsesDedicatedSafePublicationAudit() throws Exception {
        UUID pageId = UUID.randomUUID();
        Page page = withId(new Page("about", "About", "من نحن", PageType.ABOUT), pageId);
        when(pages.findByIdAndDeletedAtIsNull(pageId)).thenReturn(Optional.of(page));
        when(pages.save(page)).thenReturn(page);

        Page result = service.publishPage(pageId, user);

        assertThat(result.getPublishedAt()).isEqualTo(Instant.parse("2026-07-14T12:00:00Z"));
        org.mockito.InOrder order = org.mockito.Mockito.inOrder(pages, audits);
        order.verify(pages).save(page);
        order.verify(audits).recordPublicContentPublished(
                companyId, null, userId, pageId, "PAGE", "DRAFT");
        verify(audits, never()).record(any(AuditCommand.class));
    }

    @Test
    void failedPagePublicationPersistenceDoesNotWriteSuccessAudit() throws Exception {
        UUID pageId = UUID.randomUUID();
        Page page = withId(new Page("about", "About", "من نحن", PageType.ABOUT), pageId);
        when(pages.findByIdAndDeletedAtIsNull(pageId)).thenReturn(Optional.of(page));
        when(pages.save(page)).thenThrow(new IllegalStateException("database unavailable"));

        assertThatThrownBy(() -> service.publishPage(pageId, user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("database unavailable");

        verify(audits, never()).recordPublicContentPublished(
                any(), any(), any(), any(), any(), any());
    }

    @Test
    void repeatedPagePublicationIsSafeAndDoesNotDuplicatePersistenceOrAudit() throws Exception {
        UUID pageId = UUID.randomUUID();
        Page page = withId(new Page("about", "About", "من نحن", PageType.ABOUT), pageId);
        page.publish(Instant.parse("2026-07-13T12:00:00Z"));
        when(pages.findByIdAndDeletedAtIsNull(pageId)).thenReturn(Optional.of(page));

        Page result = service.publishPage(pageId, user);

        assertThat(result).isSameAs(page);
        assertThat(result.getPublishedAt()).isEqualTo(Instant.parse("2026-07-13T12:00:00Z"));
        verify(pages, never()).save(any(Page.class));
        verifyNoInteractions(audits);
    }

    @Test
    void updatesLegalDocumentAndAuditsFieldNamesWithoutDocumentValues() throws Exception {
        UUID id = UUID.randomUUID();
        LegalDocument document = withId(new LegalDocument(
                LegalDocumentType.PRIVACY_POLICY, "1.0", "Privacy", "الخصوصية",
                "<p>Old</p>", "<p>قديم</p>"), id);
        when(legalDocuments.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.of(document));
        when(legalDocuments.save(document)).thenReturn(document);

        service.updateLegalDocument(id, "1.0", "New privacy", "خصوصية جديدة",
                "<p>New</p>", "<p>جديد</p>", user);

        verify(audits).recordLegalDocumentChanged(
                companyId, userId, id, "PRIVACY_POLICY", "1.0", "1.0",
                java.util.List.of("titleEn", "titleAr", "bodyEn", "bodyAr"));
    }

    @Test
    void legalDocumentAuditContainsOnlyActuallyChangedFieldNames() throws Exception {
        UUID id = UUID.randomUUID();
        LegalDocument document = withId(new LegalDocument(
                LegalDocumentType.PRIVACY_POLICY, "1.0", "Privacy", "الخصوصية",
                "<p>Old</p>", "<p>قديم</p>"), id);
        when(legalDocuments.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.of(document));
        when(legalDocuments.save(document)).thenReturn(document);

        service.updateLegalDocument(id, "1.0", "Updated privacy", "الخصوصية",
                "<p>Old</p>", "<p>قديم</p>", user);

        org.mockito.InOrder order = org.mockito.Mockito.inOrder(legalDocuments, audits);
        order.verify(legalDocuments).save(document);
        order.verify(audits).recordLegalDocumentChanged(
                companyId, userId, id, "PRIVACY_POLICY", "1.0", "1.0",
                List.of("titleEn"));
    }

    @Test
    void noOpLegalDocumentUpdateDoesNotPersistOrAudit() throws Exception {
        UUID id = UUID.randomUUID();
        LegalDocument document = withId(new LegalDocument(
                LegalDocumentType.PRIVACY_POLICY, "1.0", "Privacy", "الخصوصية",
                "<p>Old</p>", "<p>قديم</p>"), id);
        when(legalDocuments.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.of(document));

        service.updateLegalDocument(id, "1.0", "Privacy", "الخصوصية",
                "<p>Old</p>", "<p>قديم</p>", user);

        verify(legalDocuments, never()).save(any(LegalDocument.class));
        verifyNoInteractions(audits);
    }

    @Test
    void failedLegalDocumentPersistenceDoesNotWriteChangeAudit() throws Exception {
        UUID id = UUID.randomUUID();
        LegalDocument document = withId(new LegalDocument(
                LegalDocumentType.PRIVACY_POLICY, "1.0", "Privacy", "الخصوصية",
                "<p>Old</p>", "<p>قديم</p>"), id);
        when(legalDocuments.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.of(document));
        when(legalDocuments.save(document)).thenThrow(new IllegalStateException("database unavailable"));

        assertThatThrownBy(() -> service.updateLegalDocument(id, "1.0", "Updated", "الخصوصية",
                        "<p>Old</p>", "<p>قديم</p>", user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("database unavailable");

        verify(audits, never()).recordLegalDocumentChanged(
                any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void refusesUpdatesToPublishedLegalDocumentVersions() throws Exception {
        UUID id = UUID.randomUUID();
        LegalDocument document = withId(new LegalDocument(
                LegalDocumentType.PRIVACY_POLICY, "1.0", "Privacy", "الخصوصية",
                "<p>Old</p>", "<p>قديم</p>"), id);
        document.publish(Instant.parse("2026-07-14T12:00:00Z"));
        when(legalDocuments.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.of(document));

        assertThatThrownBy(() -> service.updateLegalDocument(id, "1.0", "Updated", "الخصوصية",
                        "<p>Old</p>", "<p>قديم</p>", user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("immutable");
        verify(legalDocuments, never()).save(any(LegalDocument.class));
        verifyNoInteractions(audits);
    }

    @Test
    void stalePageVersionDoesNotMutate() throws Exception {
        UUID pageId = UUID.randomUUID();
        Page page = withId(new Page("about", "About", "من نحن", PageType.ABOUT), pageId);
        Field version = com.ikal.ops.common.domain.BaseEntity.class.getDeclaredField("version");
        version.setAccessible(true);
        version.set(page, 4L);
        when(pages.findByIdAndDeletedAtIsNull(pageId)).thenReturn(Optional.of(page));

        assertThatThrownBy(() -> service.updatePage(pageId, "about", "About", "من نحن",
                        PageType.ABOUT, 3L, user))
                .isInstanceOf(jakarta.persistence.OptimisticLockException.class)
                .hasMessageContaining("stale");
        verify(pages, never()).save(page);
    }

    @Test
    void missingManagedResourceUsesNonEnumeratingException() {
        UUID id = UUID.randomUUID();
        when(pages.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.publishPage(id, user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class)
                .hasMessage("page.not_found_or_access_denied");
        verifyNoInteractions(audits);
    }

    private static <T extends BaseEntity> T withId(T entity) throws Exception {
        return withId(entity, UUID.randomUUID());
    }

    private static <T extends BaseEntity> T withId(T entity, UUID id) throws Exception {
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
        return entity;
    }
}
