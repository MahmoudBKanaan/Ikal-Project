package com.ikal.ops.content.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.search.ArabicSearchNormalizer;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;
import org.springframework.util.StringUtils;

/** Bilingual public-content page defined by SKB v3 section 23.1. */
@Entity
@Table(name = "pages")
public class Page extends BaseEntity {
    private static final Pattern SLUG_PATTERN = Pattern.compile("[a-z0-9]+(?:-[a-z0-9]+)*");

    @Column(name = "slug", nullable = false, unique = true, length = 160)
    private String slug;

    @Column(name = "title_en", nullable = false, length = 255)
    private String titleEn;

    @Column(name = "title_ar", nullable = false, length = 255)
    private String titleAr;

    @Column(name = "normalized_search_text", nullable = false, columnDefinition = "TEXT")
    private String normalizedSearchText;

    @Enumerated(EnumType.STRING)
    @Column(name = "page_type", nullable = false, length = 50)
    private PageType pageType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private PageStatus status;

    @Column(name = "published_at")
    private Instant publishedAt;

    protected Page() {
    }

    public Page(String slug, String titleEn, String titleAr, PageType pageType) {
        this.slug = normalizeSlug(slug);
        this.titleEn = requireTitle(titleEn, "titleEn");
        this.titleAr = requireTitle(titleAr, "titleAr");
        refreshNormalizedSearchText();
        this.pageType = Objects.requireNonNull(pageType, "pageType is required");
        this.status = PageStatus.DRAFT;
    }

    public void update(String slug, String titleEn, String titleAr, PageType pageType) {
        String updatedSlug = normalizeSlug(slug);
        String updatedTitleEn = requireTitle(titleEn, "titleEn");
        String updatedTitleAr = requireTitle(titleAr, "titleAr");
        PageType updatedPageType = Objects.requireNonNull(pageType, "pageType is required");
        this.slug = updatedSlug;
        this.titleEn = updatedTitleEn;
        this.titleAr = updatedTitleAr;
        refreshNormalizedSearchText();
        this.pageType = updatedPageType;
    }

    public void publish(Instant publishedAt) {
        Instant publicationTime = Objects.requireNonNull(publishedAt, "publishedAt is required");
        transition(PageStatus.PUBLISHED);
        this.publishedAt = publicationTime;
    }

    public void moveToDraft() {
        transition(PageStatus.DRAFT);
        publishedAt = null;
    }

    public void archive() {
        transition(PageStatus.ARCHIVED);
    }

    private void transition(PageStatus target) {
        if (status == target) {
            return;
        }
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException("Page cannot transition from " + status + " to " + target);
        }
        status = target;
    }

    public String getSlug() {
        return slug;
    }

    public String getTitleEn() {
        return titleEn;
    }

    public String getTitleAr() {
        return titleAr;
    }

    public String getNormalizedSearchText() {
        return normalizedSearchText;
    }

    public void refreshNormalizedSearchText() {
        normalizedSearchText = ArabicSearchNormalizer.normalizeForSearch(
                titleAr + " " + titleEn + " " + slug);
    }

    public PageType getPageType() {
        return pageType;
    }

    public PageStatus getStatus() {
        return status;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    /** Normalizes and validates the canonical public lookup key. */
    public static String normalizeSlug(String value) {
        String slug = requireText(value, "slug is required").toLowerCase(Locale.ROOT);
        if (slug.length() > 160 || !SLUG_PATTERN.matcher(slug).matches()) {
            throw new IllegalArgumentException("slug is invalid");
        }
        return slug;
    }

    private static String requireTitle(String value, String fieldName) {
        String title = requireText(value, fieldName + " is required");
        if (title.length() > 255
                || title.chars().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(title)) {
            throw new IllegalArgumentException(fieldName + " is invalid");
        }
        return title;
    }

    private static String requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}
