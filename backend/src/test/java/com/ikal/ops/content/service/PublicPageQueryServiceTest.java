package com.ikal.ops.content.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.content.domain.ContentBlock;
import com.ikal.ops.content.domain.ContentBlockStatus;
import com.ikal.ops.content.domain.ContentBlockType;
import com.ikal.ops.content.domain.Page;
import com.ikal.ops.content.domain.PageStatus;
import com.ikal.ops.content.domain.PageType;
import com.ikal.ops.content.dto.PublicContentBlockResponse;
import com.ikal.ops.content.dto.PublicPageResponse;
import com.ikal.ops.content.repository.ContentBlockRepository;
import com.ikal.ops.content.repository.PageRepository;
import java.lang.reflect.Field;
import java.time.Instant;
import java.util.List;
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
class PublicPageQueryServiceTest {

    @Mock private PageRepository pages;
    @Mock private ContentBlockRepository contentBlocks;

    private PublicPageQueryService service;

    @BeforeEach
    void setUp() {
        service = new PublicPageQueryService(pages, contentBlocks);
    }

    @Test
    void looksUpOnlyPublishedPageByNormalizedSlugAndReturnsEnglishContent() throws Exception {
        UUID pageId = UUID.randomUUID();
        Page page = publishedPage(pageId);
        ContentBlock block = block(pageId, "introduction", "<p>Welcome</p>", "<p>مرحبا</p>", 10);
        when(pages.findBySlugAndStatusAndDeletedAtIsNull("about-us", PageStatus.PUBLISHED))
                .thenReturn(Optional.of(page));
        when(contentBlocks
                .findAllByPageIdAndStatusAndDeletedAtIsNullOrderBySortOrderAscBlockKeyAsc(
                        pageId, ContentBlockStatus.ACTIVE))
                .thenReturn(List.of(block));

        PublicPageResponse response = service.getBySlug("  ABOUT-US  ", "en-SA");

        assertThat(response.slug()).isEqualTo("about-us");
        assertThat(response.title()).isEqualTo("About us");
        assertThat(response.publishedAt()).isEqualTo(Instant.parse("2026-07-14T12:00:00Z"));
        assertThat(response.contentBlocks()).singleElement().satisfies(result -> {
            assertThat(result.blockKey()).isEqualTo("introduction");
            assertThat(result.content()).isEqualTo("<p>Welcome</p>");
            assertThat(result.sortOrder()).isEqualTo(10);
        });
    }

    @Test
    void localizesPageAndBlocksToArabic() throws Exception {
        UUID pageId = UUID.randomUUID();
        Page page = publishedPage(pageId);
        ContentBlock block = block(pageId, "introduction", "Welcome", "مرحبا", 0);
        when(pages.findBySlugAndStatusAndDeletedAtIsNull("about-us", PageStatus.PUBLISHED))
                .thenReturn(Optional.of(page));
        when(contentBlocks
                .findAllByPageIdAndStatusAndDeletedAtIsNullOrderBySortOrderAscBlockKeyAsc(
                        pageId, ContentBlockStatus.ACTIVE))
                .thenReturn(List.of(block));

        PublicPageResponse response = service.getBySlug("about-us", "ar-SA");

        assertThat(response.title()).isEqualTo("من نحن");
        assertThat(response.contentBlocks()).extracting(PublicContentBlockResponse::content)
                .containsExactly("مرحبا");
    }

    @Test
    void missingOrUnpublishedPageUsesNonEnumeratingOutcomeAndDoesNotLoadBlocks() {
        when(pages.findBySlugAndStatusAndDeletedAtIsNull("private-page", PageStatus.PUBLISHED))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getBySlug("private-page", "en"))
                .isInstanceOf(NotFoundOrAccessDeniedException.class)
                .hasMessage("page.not_found_or_access_denied");
        verifyNoInteractions(contentBlocks);
    }

    @Test
    void failsClosedIfRepositoryUnexpectedlyReturnsDraftPage() {
        Page draft = new Page("private-page", "Private", "خاص", PageType.ABOUT);
        when(pages.findBySlugAndStatusAndDeletedAtIsNull("private-page", PageStatus.PUBLISHED))
                .thenReturn(Optional.of(draft));

        assertThatThrownBy(() -> service.getBySlug("private-page", "en"))
                .isInstanceOf(NotFoundOrAccessDeniedException.class)
                .hasMessage("page.not_found_or_access_denied");
        verifyNoInteractions(contentBlocks);
    }

    @Test
    void filtersInactiveBlockEvenIfRepositoryUnexpectedlyReturnsIt() throws Exception {
        UUID pageId = UUID.randomUUID();
        Page page = publishedPage(pageId);
        ContentBlock active = block(pageId, "active", "Visible", "ظاهر", 1);
        ContentBlock inactive = block(pageId, "inactive", "Private", "خاص", 2);
        inactive.deactivate("not ready for publication");
        when(pages.findBySlugAndStatusAndDeletedAtIsNull("about-us", PageStatus.PUBLISHED))
                .thenReturn(Optional.of(page));
        when(contentBlocks.findAllByPageIdAndStatusAndDeletedAtIsNullOrderBySortOrderAscBlockKeyAsc(
                pageId, ContentBlockStatus.ACTIVE)).thenReturn(List.of(active, inactive));

        PublicPageResponse response = service.getBySlug("about-us", "en");

        assertThat(response.contentBlocks())
                .extracting(PublicContentBlockResponse::blockKey)
                .containsExactly("active");
    }

    @Test
    void rejectsInvalidSlugBeforeDatabaseLookup() {
        assertThatThrownBy(() -> service.getBySlug("not a slug", "en"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("slug is invalid");

        verifyNoInteractions(pages, contentBlocks);
    }

    @Test
    void publicResponseCannotBeMutatedAndDoesNotExposeBilingualFields() throws Exception {
        PublicPageResponse response = new PublicPageResponse(
                "about", "About", PageType.ABOUT, Instant.now(), List.of());

        assertThatThrownBy(() -> response.contentBlocks().add(null))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThat(PublicPageResponse.class.getRecordComponents())
                .extracting(component -> component.getName())
                .contains("title")
                .doesNotContain("titleEn", "titleAr");
        assertThat(PublicContentBlockResponse.class.getRecordComponents())
                .extracting(component -> component.getName())
                .contains("content")
                .doesNotContain("contentEn", "contentAr");
    }

    private static Page publishedPage(UUID id) throws Exception {
        Page page = new Page("about-us", "About us", "من نحن", PageType.ABOUT);
        setId(page, id);
        page.publish(Instant.parse("2026-07-14T12:00:00Z"));
        return page;
    }

    private static ContentBlock block(
            UUID pageId, String key, String contentEn, String contentAr, int sortOrder)
            throws Exception {
        ContentBlock block = new ContentBlock(
                pageId, key, contentEn, contentAr, ContentBlockType.RICH_TEXT, sortOrder);
        setId(block, UUID.randomUUID());
        return block;
    }

    private static void setId(BaseEntity entity, UUID id) throws Exception {
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
