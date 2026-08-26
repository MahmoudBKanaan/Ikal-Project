package com.ikal.ops.content.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.content.domain.Banner;
import com.ikal.ops.content.domain.ContentBlock;
import com.ikal.ops.content.domain.ContentBlockType;
import com.ikal.ops.content.domain.FAQ;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.content.domain.LegalDocument;
import com.ikal.ops.content.domain.LegalDocumentStatus;
import com.ikal.ops.content.domain.LegalDocumentType;
import com.ikal.ops.content.domain.Page;
import com.ikal.ops.content.domain.PageStatus;
import com.ikal.ops.content.domain.PageType;
import com.ikal.ops.content.repository.BannerRepository;
import com.ikal.ops.content.repository.ContentBlockRepository;
import com.ikal.ops.content.repository.FAQRepository;
import com.ikal.ops.content.repository.LegalDocumentRepository;
import com.ikal.ops.content.repository.PageRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.time.Clock;
import jakarta.persistence.OptimisticLockException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultContentManagementService implements ContentManagementService {
    private static final String CONTENT_MANAGE = "content.manage";

    private final PageRepository pages;
    private final ContentBlockRepository blocks;
    private final BannerRepository banners;
    private final FAQRepository faqs;
    private final LegalDocumentRepository legalDocuments;
    private final PermissionService permissions;
    private final AuditService audits;
    private final Clock clock;

    @Autowired
    public DefaultContentManagementService(
            PageRepository pages, ContentBlockRepository blocks, BannerRepository banners,
            FAQRepository faqs, LegalDocumentRepository legalDocuments,
            PermissionService permissions, AuditService audits) {
        this(pages, blocks, banners, faqs, legalDocuments, permissions, audits, Clock.systemUTC());
    }

    DefaultContentManagementService(
            PageRepository pages, ContentBlockRepository blocks, BannerRepository banners,
            FAQRepository faqs, LegalDocumentRepository legalDocuments,
            PermissionService permissions, AuditService audits, Clock clock) {
        this.pages = Objects.requireNonNull(pages);
        this.blocks = Objects.requireNonNull(blocks);
        this.banners = Objects.requireNonNull(banners);
        this.faqs = Objects.requireNonNull(faqs);
        this.legalDocuments = Objects.requireNonNull(legalDocuments);
        this.permissions = Objects.requireNonNull(permissions);
        this.audits = Objects.requireNonNull(audits);
        this.clock = Objects.requireNonNull(clock);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Page> listPages(CurrentUser user) {
        authorizeRead(user);
        return List.copyOf(pages.findAllByDeletedAtIsNullOrderBySlugAsc());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Page> listPages(String query, CurrentUser user) {
        authorizeRead(user);
        String searchQuery = query == null || query.isBlank() ? null : query.trim();
        return List.copyOf(pages.searchAccessible(searchQuery));
    }

    @Override @Transactional
    public Page createPage(String slug, String titleEn, String titleAr, PageType type, CurrentUser user) {
        CurrentUser actor = authorize(user);
        String normalizedSlug = Page.normalizeSlug(slug);
        if (pages.existsBySlugAndDeletedAtIsNull(normalizedSlug)) {
            throw new IllegalArgumentException("slug is already in use");
        }
        Page saved = pages.save(new Page(normalizedSlug, titleEn, titleAr, type));
        audit(actor, null, "content.page.created", "PAGE", saved.getId());
        return saved;
    }

    @Override @Transactional
    public Page updatePage(UUID id, String slug, String titleEn, String titleAr, PageType type, Long expectedVersion,
            CurrentUser user) {
        CurrentUser actor = authorize(user);
        Page page = loadPage(id);
        requireFresh(page, expectedVersion);
        String normalizedSlug = Page.normalizeSlug(slug);
        pages.findBySlugAndDeletedAtIsNull(normalizedSlug)
                .filter(other -> !other.getId().equals(page.getId()))
                .ifPresent(other -> { throw new IllegalArgumentException("slug is already in use"); });
        page.update(normalizedSlug, titleEn, titleAr, type);
        Page saved = pages.save(page);
        audit(actor, null, "content.page.updated", "PAGE", saved.getId());
        return saved;
    }

    @Override @Transactional
    public Page publishPage(UUID id, CurrentUser user) {
        CurrentUser actor = authorize(user);
        Page page = loadPage(id);
        if (page.getStatus() == PageStatus.PUBLISHED) {
            return page;
        }
        String previous = page.getStatus().name();
        page.publish(clock.instant());
        Page saved = pages.save(page);
        audits.recordPublicContentPublished(actor.ikalCompanyId(), null, actor.userId(),
                saved.getId(), "PAGE", previous);
        return saved;
    }

    @Override
    @Transactional
    public Page unpublishPage(UUID id, CurrentUser user) {
        CurrentUser actor = authorize(user);
        Page page = loadPage(id);
        page.moveToDraft();
        Page saved = pages.save(page);
        audit(actor, null, "content.page.unpublished", "PAGE", saved.getId());
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ContentBlock> listBlocks(UUID pageId, CurrentUser user) {
        authorizeRead(user);
        loadPage(pageId);
        return List.copyOf(blocks.findAllByPageIdAndDeletedAtIsNullOrderBySortOrderAsc(pageId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Banner> listBanners(CurrentUser user) {
        authorizeRead(user);
        return List.copyOf(banners.findAllByDeletedAtIsNullOrderByCreatedAtDesc());
    }

    @Override
    @Transactional(readOnly = true)
    public List<FAQ> listFaqs(CurrentUser user) {
        authorizeRead(user);
        return List.copyOf(faqs.findAllByDeletedAtIsNullOrderBySortOrderAsc());
    }

    @Override
    @Transactional(readOnly = true)
    public List<LegalDocument> listLegalDocuments(CurrentUser user) {
        authorizeRead(user);
        return List.copyOf(legalDocuments.findAllByDeletedAtIsNullOrderByCreatedAtDesc());
    }

    @Override @Transactional
    public ContentBlock createContentBlock(UUID pageId, String key, String contentEn, String contentAr,
            ContentBlockType type, Integer sortOrder, CurrentUser user) {
        CurrentUser actor = authorize(user);
        Page page = loadPage(pageId);
        ContentBlock candidate = new ContentBlock(
                page.getId(), key, contentEn, contentAr, type, sortOrder);
        if (blocks.existsByPageIdAndBlockKeyAndDeletedAtIsNull(
                page.getId(), candidate.getBlockKey())) {
            throw new IllegalArgumentException("blockKey is already in use for page");
        }
        ContentBlock saved = blocks.save(candidate);
        audit(actor, null, "content.block.created", "CONTENT_BLOCK", saved.getId());
        return saved;
    }

    @Override @Transactional
    public ContentBlock updateContentBlock(UUID id, String key, String contentEn, String contentAr,
            ContentBlockType type, Integer sortOrder, Long expectedVersion, CurrentUser user) {
        CurrentUser actor = authorize(user);
        ContentBlock block = loadBlock(id);
        requireFresh(block, expectedVersion);
        loadPage(block.getPageId());
        String normalizedKey = requireBlockKey(key);
        blocks.findByPageIdAndBlockKeyAndDeletedAtIsNull(block.getPageId(), normalizedKey)
                .filter(other -> !other.getId().equals(block.getId()))
                .ifPresent(other -> { throw new IllegalArgumentException("blockKey is already in use for page"); });
        block.renameKey(normalizedKey);
        block.updateContent(contentEn, contentAr, type);
        block.changeSortOrder(sortOrder);
        ContentBlock saved = blocks.save(block);
        audit(actor, null, "content.block.updated", "CONTENT_BLOCK", saved.getId());
        return saved;
    }

    @Override @Transactional
    public Banner createBanner(UUID brandId, String titleEn, String titleAr, String imageFileId,
            String targetUrl, CurrentUser user) {
        CurrentUser actor = authorize(user);
        Banner saved = banners.save(new Banner(brandId, titleEn, titleAr, imageFileId, targetUrl));
        audit(actor, brandId, "content.banner.created", "BANNER", saved.getId());
        return saved;
    }

    @Override @Transactional
    public Banner updateBanner(UUID id, UUID brandId, String titleEn, String titleAr,
            String imageFileId, String targetUrl, Long expectedVersion, CurrentUser user) {
        CurrentUser actor = authorize(user);
        Banner banner = banners.findByIdAndDeletedAtIsNull(requireId(id))
                .orElseThrow(() -> notFound("banner"));
        requireFresh(banner, expectedVersion);
        banner.update(brandId, titleEn, titleAr, imageFileId, targetUrl);
        Banner saved = banners.save(banner);
        audit(actor, brandId, "content.banner.updated", "BANNER", saved.getId());
        return saved;
    }

    @Override @Transactional
    public FAQ createFaq(String questionEn, String questionAr, String answerEn, String answerAr,
            Integer sortOrder, CurrentUser user) {
        CurrentUser actor = authorize(user);
        FAQ saved = faqs.save(new FAQ(questionEn, questionAr, answerEn, answerAr, sortOrder));
        audit(actor, null, "content.faq.created", "FAQ", saved.getId());
        return saved;
    }

    @Override @Transactional
    public FAQ updateFaq(UUID id, String questionEn, String questionAr, String answerEn, String answerAr,
            Integer sortOrder, Long expectedVersion, CurrentUser user) {
        CurrentUser actor = authorize(user);
        FAQ faq = faqs.findByIdAndDeletedAtIsNull(requireId(id)).orElseThrow(() -> notFound("faq"));
        requireFresh(faq, expectedVersion);
        faq.update(questionEn, questionAr, answerEn, answerAr);
        faq.changeSortOrder(sortOrder);
        FAQ saved = faqs.save(faq);
        audit(actor, null, "content.faq.updated", "FAQ", saved.getId());
        return saved;
    }

    @Override @Transactional
    public LegalDocument createLegalDocument(LegalDocumentType type, String version, String titleEn,
            String titleAr, String bodyEn, String bodyAr, CurrentUser user) {
        CurrentUser actor = authorize(user);
        LegalDocument candidate = new LegalDocument(type, version, titleEn, titleAr, bodyEn, bodyAr);
        if (legalDocuments.findByTypeAndDocumentVersionAndDeletedAtIsNull(
                candidate.getType(), candidate.getDocumentVersion()).isPresent()) {
            throw new IllegalArgumentException("legal document version already exists");
        }
        LegalDocument saved = legalDocuments.save(candidate);
        audit(actor, null, "content.legal_document.created", "LEGAL_DOCUMENT", saved.getId());
        return saved;
    }

    @Override @Transactional
    public LegalDocument updateLegalDocument(UUID id, String version, String titleEn, String titleAr,
            String bodyEn, String bodyAr, Long expectedVersion, CurrentUser user) {
        CurrentUser actor = authorize(user);
        LegalDocument document = legalDocuments.findByIdAndDeletedAtIsNull(requireId(id))
                .orElseThrow(() -> notFound("legal_document"));
        requireFresh(document, expectedVersion);
        if (document.getStatus() != LegalDocumentStatus.DRAFT) {
            throw new IllegalStateException(
                    "published legal document versions are immutable; create a new version");
        }
        String previousVersion = document.getDocumentVersion();
        String previousTitleEn = document.getTitleEn();
        String previousTitleAr = document.getTitleAr();
        String previousBodyEn = document.getBodyEn();
        String previousBodyAr = document.getBodyAr();
        document.update(version, titleEn, titleAr, bodyEn, bodyAr);
        List<String> changedFields = new ArrayList<>();
        addIfChanged(changedFields, "titleEn", previousTitleEn, document.getTitleEn());
        addIfChanged(changedFields, "titleAr", previousTitleAr, document.getTitleAr());
        addIfChanged(changedFields, "bodyEn", previousBodyEn, document.getBodyEn());
        addIfChanged(changedFields, "bodyAr", previousBodyAr, document.getBodyAr());
        if (changedFields.isEmpty()) {
            return document;
        }
        LegalDocument saved = legalDocuments.save(document);
        audits.recordLegalDocumentChanged(actor.ikalCompanyId(), actor.userId(), saved.getId(),
                saved.getType().name(), previousVersion, saved.getDocumentVersion(),
                changedFields);
        return saved;
    }

    private CurrentUser authorize(CurrentUser user) {
        CurrentUser actor = Objects.requireNonNull(user, "user is required");
        permissions.require(actor, CONTENT_MANAGE, RequiredScope.ikalCompany(actor.ikalCompanyId()));
        return actor;
    }

    private CurrentUser authorizeRead(CurrentUser user) {
        CurrentUser actor = Objects.requireNonNull(user, "user is required");
        permissions.requireAny(actor,
                List.of(CONTENT_MANAGE, "content.publish", "content.preview", "content.read", "legal.publish"),
                RequiredScope.ikalCompany(actor.ikalCompanyId()));
        return actor;
    }

    private static void requireFresh(BaseEntity entity, Long expectedVersion) {
        if (expectedVersion == null) {
            return;
        }
        long current = entity.getVersion() == null ? 0L : entity.getVersion();
        if (current != expectedVersion) {
            throw new OptimisticLockException("Content version is stale");
        }
    }

    private Page loadPage(UUID id) {
        return pages.findByIdAndDeletedAtIsNull(requireId(id)).orElseThrow(() -> notFound("page"));
    }

    private ContentBlock loadBlock(UUID id) {
        return blocks.findByIdAndDeletedAtIsNull(requireId(id))
                .orElseThrow(() -> notFound("content_block"));
    }

    private void audit(CurrentUser actor, UUID brandId, String action, String type, UUID id) {
        audits.record(AuditCommand.of(actor.ikalCompanyId(), null, brandId, actor.userId(), action, type, id));
    }

    private static UUID requireId(UUID id) {
        return Objects.requireNonNull(id, "id is required");
    }

    private static String requireBlockKey(String key) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("blockKey is required");
        }
        String normalized = key.trim();
        if (normalized.length() > 100) {
            throw new IllegalArgumentException("blockKey exceeds maximum length 100");
        }
        return normalized;
    }

    private static void addIfChanged(
            List<String> changedFields, String field, String before, String after) {
        if (!Objects.equals(before, after)) {
            changedFields.add(field);
        }
    }

    private static NotFoundOrAccessDeniedException notFound(String resource) {
        return NotFoundOrAccessDeniedException.forResource(resource);
    }
}
