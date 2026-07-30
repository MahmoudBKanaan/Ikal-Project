package com.ikal.ops.content.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.common.i18n.LocalizedDisplayFieldResolver;
import com.ikal.ops.content.domain.ContentBlockStatus;
import com.ikal.ops.content.domain.Page;
import com.ikal.ops.content.domain.PageStatus;
import com.ikal.ops.content.dto.PublicContentBlockResponse;
import com.ikal.ops.content.dto.PublicPageResponse;
import com.ikal.ops.content.repository.ContentBlockRepository;
import com.ikal.ops.content.repository.PageRepository;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read-only public lookup for published CMS pages (SKB v3 section 23). */
@Service
public class PublicPageQueryService {
    private final PageRepository pages;
    private final ContentBlockRepository contentBlocks;

    public PublicPageQueryService(PageRepository pages, ContentBlockRepository contentBlocks) {
        this.pages = Objects.requireNonNull(pages, "pages is required");
        this.contentBlocks = Objects.requireNonNull(contentBlocks, "contentBlocks is required");
    }

    @Transactional(readOnly = true)
    public PublicPageResponse getBySlug(String slug, String locale) {
        Page page = pages.findBySlugAndStatusAndDeletedAtIsNull(
                        Page.normalizeSlug(slug), PageStatus.PUBLISHED)
                .filter(PublicPageQueryService::isPublished)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("page"));

        var blocks = contentBlocks
                .findAllByPageIdAndStatusAndDeletedAtIsNullOrderBySortOrderAscBlockKeyAsc(
                        page.getId(), ContentBlockStatus.ACTIVE)
                .stream()
                .filter(block -> block.getStatus() == ContentBlockStatus.ACTIVE
                        && !block.isDeleted())
                .map(block -> new PublicContentBlockResponse(
                        block.getBlockKey(),
                        LocalizedDisplayFieldResolver.resolve(
                                block.getContentAr(), block.getContentEn(), locale),
                        block.getType(),
                        block.getSortOrder()))
                .toList();

        return new PublicPageResponse(
                page.getSlug(),
                LocalizedDisplayFieldResolver.displayTitle(
                        page.getTitleAr(), page.getTitleEn(), locale),
                page.getPageType(),
                page.getPublishedAt(),
                blocks);
    }

    private static boolean isPublished(Page page) {
        return page != null
                && page.getStatus() == PageStatus.PUBLISHED
                && page.getPublishedAt() != null
                && !page.isDeleted();
    }
}
